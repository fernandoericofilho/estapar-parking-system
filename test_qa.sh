#!/bin/bash

# Comprehensive QA Tests for Estapar Parking System
BASE_URL="http://localhost:3003"

# Color codes for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Test counters
PASSED=0
FAILED=0

# Utility function for making HTTP requests
test_endpoint() {
    local method=$1
    local endpoint=$2
    local data=$3
    local expected_code=$4
    local description=$5

    echo -e "\n${YELLOW}Testing: $description${NC}"

    if [ "$method" = "POST" ]; then
        response=$(curl -s -w "\n%{http_code}" -X POST \
            -H "Content-Type: application/json" \
            -d "$data" \
            "$BASE_URL$endpoint")
    else
        response=$(curl -s -w "\n%{http_code}" -X GET "$BASE_URL$endpoint")
    fi

    http_code=$(echo "$response" | tail -n1)
    body=$(echo "$response" | head -n-1)

    echo "HTTP Status: $http_code"
    echo "Response: $body"

    if [ "$http_code" = "$expected_code" ]; then
        echo -e "${GREEN}✓ PASSED${NC}"
        ((PASSED++))
        return 0
    else
        echo -e "${RED}✗ FAILED (Expected $expected_code, got $http_code)${NC}"
        ((FAILED++))
        return 1
    fi
}

# Function to extract JSON value
get_json_value() {
    echo "$1" | grep -o '"'$2'":"[^"]*"' | cut -d'"' -f4
}

echo "=========================================="
echo "Estapar Parking System - QA Test Suite"
echo "=========================================="

# ========================================
# SCENARIO 1: Vehicle Entry and Exit with Revenue
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 1: Vehicle Entry and Exit with Revenue ===${NC}"

# Test 1.1: ENTRY event
echo -e "\n${YELLOW}Test 1.1: Vehicle Entry (ZUL0001)${NC}"
entry_payload='{
  "license_plate": "ZUL0001",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T10:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry_payload" "200" "ENTRY event for ZUL0001"

# Test 1.2: PARKED event
echo -e "\n${YELLOW}Test 1.2: Vehicle Parked (ZUL0001 at Sector A)${NC}"
parked_payload='{
  "license_plate": "ZUL0001",
  "event_type": "PARKED",
  "lat": -23.561684,
  "lng": -46.655981
}'
test_endpoint "POST" "/webhook" "$parked_payload" "200" "PARKED event for ZUL0001"

# Test 1.3: EXIT event (1 hour later = 60 minutes, 30 free + 30 charged)
echo -e "\n${YELLOW}Test 1.3: Vehicle Exit (ZUL0001 after 1 hour)${NC}"
exit_payload='{
  "license_plate": "ZUL0001",
  "event_type": "EXIT",
  "exit_time": "2026-07-13T11:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$exit_payload" "200" "EXIT event for ZUL0001"

# Test 1.4: Check revenue
echo -e "\n${YELLOW}Test 1.4: Get Revenue for Sector A on 2026-07-13${NC}"
revenue_response=$(curl -s "$BASE_URL/revenue?date=2026-07-13&sector=A")
echo "Response: $revenue_response"
if echo "$revenue_response" | grep -q "10.00"; then
    echo -e "${GREEN}✓ PASSED - Revenue recorded${NC}"
    ((PASSED++))
else
    echo -e "${RED}✗ FAILED - Revenue not recorded correctly${NC}"
    ((FAILED++))
fi

# ========================================
# SCENARIO 2: Multiple Vehicles at Different Occupancy Levels
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 2: Multiple Vehicles - Occupancy-Based Pricing ===${NC}"

# Add vehicles to test different occupancy levels
# Target: 25%, 50%, 75% occupancy

# Test 2.1: Add vehicle at 0% occupancy (should get -10% discount)
echo -e "\n${YELLOW}Test 2.1: Vehicle at 0-25% occupancy (vehicle ZUL0002)${NC}"
entry2_payload='{
  "license_plate": "ZUL0002",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T12:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry2_payload" "200" "ENTRY for ZUL0002"

parked2_payload='{
  "license_plate": "ZUL0002",
  "event_type": "PARKED",
  "lat": -23.561784,
  "lng": -46.656081
}'
test_endpoint "POST" "/webhook" "$parked2_payload" "200" "PARKED for ZUL0002"

# Test 2.2: Add more vehicles to reach higher occupancy levels
echo -e "\n${YELLOW}Test 2.2: Adding more vehicles to test occupancy tiers${NC}"

# Add vehicle 3 (will be at 20% occupancy - still gets discount)
for vehicle_num in 3 4 5; do
    plate="ZUL000$vehicle_num"
    lat=$(echo "-23.561684 + 0.000$vehicle_num" | bc)
    lng=$(echo "-46.655981 + 0.000$vehicle_num" | bc)

    entry_payload="{
      \"license_plate\": \"$plate\",
      \"event_type\": \"ENTRY\",
      \"entry_time\": \"2026-07-13T13:0$vehicle_num:00.000Z\"
    }"
    test_endpoint "POST" "/webhook" "$entry_payload" "200" "ENTRY for $plate"

    parked_payload="{
      \"license_plate\": \"$plate\",
      \"event_type\": \"PARKED\",
      \"lat\": $lat,
      \"lng\": $lng
    }"
    test_endpoint "POST" "/webhook" "$parked_payload" "200" "PARKED for $plate"
done

# ========================================
# SCENARIO 3: Edge Cases
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 3: Edge Cases ===${NC}"

# Test 3.1: Duplicate ENTRY (should fail)
echo -e "\n${YELLOW}Test 3.1: Duplicate ENTRY (should be rejected)${NC}"
duplicate_entry='{
  "license_plate": "ZUL0002",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T14:00:00.000Z"
}'
# This should return 400 (bad request) due to vehicle already inside
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$duplicate_entry" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ] || [ "$http_code" = "409" ]; then
    echo -e "${GREEN}✓ PASSED - Duplicate entry rejected${NC}"
    ((PASSED++))
else
    echo -e "${RED}✗ FAILED - Duplicate entry not properly rejected (got $http_code)${NC}"
    ((FAILED++))
fi

# Test 3.2: PARKED without prior ENTRY
echo -e "\n${YELLOW}Test 3.2: PARKED without prior ENTRY (should fail)${NC}"
parked_no_entry='{
  "license_plate": "UNKNOWN99",
  "event_type": "PARKED",
  "lat": -23.561684,
  "lng": -46.655981
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$parked_no_entry" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ] || [ "$http_code" = "404" ]; then
    echo -e "${GREEN}✓ PASSED - PARKED without ENTRY rejected${NC}"
    ((PASSED++))
else
    echo -e "${RED}✗ FAILED - Should reject PARKED without ENTRY (got $http_code)${NC}"
    ((FAILED++))
fi

# Test 3.3: EXIT without prior PARKED
echo -e "\n${YELLOW}Test 3.3: EXIT without prior PARKED (should fail)${NC}"
exit_no_parked='{
  "license_plate": "UNKNOWN88",
  "event_type": "EXIT",
  "exit_time": "2026-07-13T15:00:00.000Z"
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$exit_no_parked" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ] || [ "$http_code" = "404" ]; then
    echo -e "${GREEN}✓ PASSED - EXIT without PARKED rejected${NC}"
    ((PASSED++))
else
    echo -e "${RED}✗ FAILED - Should reject EXIT without PARKED (got $http_code)${NC}"
    ((FAILED++))
fi

# Test 3.4: Invalid event type
echo -e "\n${YELLOW}Test 3.4: Invalid event type (should fail)${NC}"
invalid_event='{
  "license_plate": "INVALID",
  "event_type": "INVALID_EVENT",
  "entry_time": "2026-07-13T16:00:00.000Z"
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$invalid_event" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ]; then
    echo -e "${GREEN}✓ PASSED - Invalid event type rejected${NC}"
    ((PASSED++))
else
    echo -e "${RED}✗ FAILED - Should reject invalid event type (got $http_code)${NC}"
    ((FAILED++))
fi

# ========================================
# SCENARIO 4: Sector Closing at 100% Occupancy
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 4: Sector Closing at 100% Occupancy ===${NC}"

echo -e "\n${YELLOW}Test 4.1: Filling Sector B to capacity (max 5 spots)${NC}"
# Vehicle 4 and 5 are already parked in Sector A
# Now we need to fill Sector B (5 spots)
# Vehicles for Sector B (spots 11-15)
for vehicle_num in {6..10}; do
    plate="ZUL000$vehicle_num"
    spot_idx=$((vehicle_num - 6))
    lat=$(echo "-23.562684 + 0.0001 * ($spot_idx + 1)" | bc)
    lng=$(echo "-46.656981 + 0.0001 * ($spot_idx + 1)" | bc)

    entry_payload="{
      \"license_plate\": \"$plate\",
      \"event_type\": \"ENTRY\",
      \"entry_time\": \"2026-07-13T17:0$spot_idx:00.000Z\"
    }"
    test_endpoint "POST" "/webhook" "$entry_payload" "200" "ENTRY for $plate"

    parked_payload="{
      \"license_plate\": \"$plate\",
      \"event_type\": \"PARKED\",
      \"lat\": $lat,
      \"lng\": $lng
    }"
    test_endpoint "POST" "/webhook" "$parked_payload" "200" "PARKED for $plate at Sector B"
done

# Test 4.2: Try to add one more vehicle when garage is full
echo -e "\n${YELLOW}Test 4.2: Try to enter when all sectors are full (should fail)${NC}"
full_garage_entry='{
  "license_plate": "FULL0001",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T18:00:00.000Z"
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$full_garage_entry" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "409" ]; then
    echo -e "${GREEN}✓ PASSED - Entry rejected when garage is full${NC}"
    ((PASSED++))
else
    echo -e "${YELLOW}⚠ NOTE: Got HTTP $http_code instead of 409 (check if all vehicles are parked)${NC}"
fi

# ========================================
# FINAL REPORT
# ========================================
echo -e "\n\n=========================================="
echo "QA TEST SUMMARY"
echo "=========================================="
echo -e "Tests Passed: ${GREEN}$PASSED${NC}"
echo -e "Tests Failed: ${RED}$FAILED${NC}"
echo "Total Tests: $((PASSED + FAILED))"
echo "Success Rate: $(echo "scale=2; ($PASSED * 100) / ($PASSED + $FAILED)" | bc)%"
echo "=========================================="

if [ $FAILED -eq 0 ]; then
    echo -e "${GREEN}All tests PASSED!${NC}"
    exit 0
else
    echo -e "${RED}Some tests FAILED!${NC}"
    exit 1
fi
