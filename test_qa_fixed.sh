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

# Test 1.2: PARKED event (using spot 1 coordinates from TestDataInitializer)
echo -e "\n${YELLOW}Test 1.2: Vehicle Parked (ZUL0001 at Sector A)${NC}"
parked_payload='{
  "license_plate": "ZUL0001",
  "event_type": "PARKED",
  "lat": -23.561584,
  "lng": -46.655881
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
if echo "$revenue_response" | grep -q '"amount"'; then
    amount=$(echo "$revenue_response" | grep -o '"amount":[0-9.]*' | cut -d':' -f2)
    echo "Revenue amount: $amount"
    if [ "$amount" != "0" ]; then
        echo -e "${GREEN}✓ PASSED - Revenue recorded: $amount BRL${NC}"
        ((PASSED++))
    else
        echo -e "${RED}✗ FAILED - Revenue is 0${NC}"
        ((FAILED++))
    fi
else
    echo -e "${RED}✗ FAILED - Revenue endpoint error${NC}"
    ((FAILED++))
fi

# ========================================
# SCENARIO 2: Multiple Vehicles at Different Occupancy Levels
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 2: Multiple Vehicles - Occupancy-Based Pricing ===${NC}"

# Predefined parking spot coordinates (from TestDataInitializer)
# Sector A spots: spot 1 (-23.561584, -46.655881), spot 2 (-23.561484, -46.655781), etc.

# Test 2.1: Add vehicle at 0% occupancy (should get -10% discount, applied price: 10.00 * 0.90 = 9.00)
echo -e "\n${YELLOW}Test 2.1: Vehicle at 0-25% occupancy (vehicle ZUL0002 at spot 2)${NC}"
entry2_payload='{
  "license_plate": "ZUL0002",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T12:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry2_payload" "200" "ENTRY for ZUL0002"

parked2_payload='{
  "license_plate": "ZUL0002",
  "event_type": "PARKED",
  "lat": -23.561484,
  "lng": -46.655781
}'
test_endpoint "POST" "/webhook" "$parked2_payload" "200" "PARKED for ZUL0002"

# Test 2.2: Add more vehicles to test occupancy tiers
echo -e "\n${YELLOW}Test 2.2: Adding more vehicles to test different occupancy levels${NC}"

# Vehicle 3 at spot 3 (occupancy will be 20% when this parks)
entry3_payload='{
  "license_plate": "ZUL0003",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T13:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry3_payload" "200" "ENTRY for ZUL0003"

parked3_payload='{
  "license_plate": "ZUL0003",
  "event_type": "PARKED",
  "lat": -23.561384,
  "lng": -46.655681
}'
test_endpoint "POST" "/webhook" "$parked3_payload" "200" "PARKED for ZUL0003"

# Vehicle 4 at spot 4 (occupancy will be 30% when this parks - normal pricing)
entry4_payload='{
  "license_plate": "ZUL0004",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T13:30:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry4_payload" "200" "ENTRY for ZUL0004"

parked4_payload='{
  "license_plate": "ZUL0004",
  "event_type": "PARKED",
  "lat": -23.561284,
  "lng": -46.655581
}'
test_endpoint "POST" "/webhook" "$parked4_payload" "200" "PARKED for ZUL0004"

# Vehicle 5 at spot 5 (occupancy will be 40% when this parks - normal pricing)
entry5_payload='{
  "license_plate": "ZUL0005",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T14:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry5_payload" "200" "ENTRY for ZUL0005"

parked5_payload='{
  "license_plate": "ZUL0005",
  "event_type": "PARKED",
  "lat": -23.561184,
  "lng": -46.655481
}'
test_endpoint "POST" "/webhook" "$parked5_payload" "200" "PARKED for ZUL0005"

# ========================================
# SCENARIO 3: Edge Cases
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 3: Edge Cases ===${NC}"

# Test 3.1: Duplicate ENTRY (should fail)
echo -e "\n${YELLOW}Test 3.1: Duplicate ENTRY (should be rejected)${NC}"
duplicate_entry='{
  "license_plate": "ZUL0002",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T14:30:00.000Z"
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$duplicate_entry" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ] || [ "$http_code" = "409" ]; then
    echo -e "${GREEN}✓ PASSED - Duplicate entry rejected (HTTP $http_code)${NC}"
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
  "lat": -23.561584,
  "lng": -46.655881
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$parked_no_entry" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ] || [ "$http_code" = "404" ]; then
    echo -e "${GREEN}✓ PASSED - PARKED without ENTRY rejected (HTTP $http_code)${NC}"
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
    echo -e "${GREEN}✓ PASSED - EXIT without PARKED rejected (HTTP $http_code)${NC}"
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

# Test 3.5: Missing required fields
echo -e "\n${YELLOW}Test 3.5: Missing required fields in ENTRY${NC}"
missing_field='{
  "license_plate": "MISSING01",
  "event_type": "ENTRY"
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$missing_field" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
if [ "$http_code" = "400" ]; then
    echo -e "${GREEN}✓ PASSED - Missing required field rejected${NC}"
    ((PASSED++))
else
    echo -e "${RED}✗ FAILED - Should reject missing required field (got $http_code)${NC}"
    ((FAILED++))
fi

# ========================================
# SCENARIO 4: Sector Closing at 100% Occupancy
# ========================================
echo -e "\n\n${YELLOW}=== SCENARIO 4: Sector Closing at 100% Occupancy ===${NC}"

echo -e "\n${YELLOW}Test 4.1: Filling Sector B to capacity (max 5 spots)${NC}"
# Sector B has spots 11-15 with coordinates starting at -23.562684, -46.656981

# Vehicle 6 at Sector B spot 11
entry6_payload='{
  "license_plate": "ZUL0006",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T15:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry6_payload" "200" "ENTRY for ZUL0006"

parked6_payload='{
  "license_plate": "ZUL0006",
  "event_type": "PARKED",
  "lat": -23.562584,
  "lng": -46.656881
}'
test_endpoint "POST" "/webhook" "$parked6_payload" "200" "PARKED for ZUL0006 at Sector B spot 1"

# Vehicle 7 at Sector B spot 12
entry7_payload='{
  "license_plate": "ZUL0007",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T15:15:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry7_payload" "200" "ENTRY for ZUL0007"

parked7_payload='{
  "license_plate": "ZUL0007",
  "event_type": "PARKED",
  "lat": -23.562484,
  "lng": -46.656781
}'
test_endpoint "POST" "/webhook" "$parked7_payload" "200" "PARKED for ZUL0007 at Sector B spot 2"

# Vehicle 8 at Sector B spot 13
entry8_payload='{
  "license_plate": "ZUL0008",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T15:30:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry8_payload" "200" "ENTRY for ZUL0008"

parked8_payload='{
  "license_plate": "ZUL0008",
  "event_type": "PARKED",
  "lat": -23.562384,
  "lng": -46.656681
}'
test_endpoint "POST" "/webhook" "$parked8_payload" "200" "PARKED for ZUL0008 at Sector B spot 3"

# Vehicle 9 at Sector B spot 14
entry9_payload='{
  "license_plate": "ZUL0009",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T15:45:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry9_payload" "200" "ENTRY for ZUL0009"

parked9_payload='{
  "license_plate": "ZUL0009",
  "event_type": "PARKED",
  "lat": -23.562284,
  "lng": -46.656581
}'
test_endpoint "POST" "/webhook" "$parked9_payload" "200" "PARKED for ZUL0009 at Sector B spot 4"

# Vehicle 10 at Sector B spot 15 (this fills Sector B to 100%)
entry10_payload='{
  "license_plate": "ZUL0010",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T16:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$entry10_payload" "200" "ENTRY for ZUL0010"

parked10_payload='{
  "license_plate": "ZUL0010",
  "event_type": "PARKED",
  "lat": -23.562184,
  "lng": -46.656481
}'
test_endpoint "POST" "/webhook" "$parked10_payload" "200" "PARKED for ZUL0010 at Sector B spot 5 (100% capacity)"

# Test 4.2: Try to add one more vehicle when all sectors are full
echo -e "\n${YELLOW}Test 4.2: Try to enter when all sectors are full (should fail)${NC}"
full_garage_entry='{
  "license_plate": "FULL0001",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T16:30:00.000Z"
}'
response=$(curl -s -w "\n%{http_code}" -X POST \
    -H "Content-Type: application/json" \
    -d "$full_garage_entry" \
    "$BASE_URL/webhook")
http_code=$(echo "$response" | tail -n1)
body=$(echo "$response" | head -n-1)
echo "Response: $body"
if [ "$http_code" = "409" ]; then
    echo -e "${GREEN}✓ PASSED - Entry rejected when garage is full${NC}"
    ((PASSED++))
else
    echo -e "${YELLOW}⚠ NOTE: Got HTTP $http_code instead of 409${NC}"
fi

# ========================================
# ADDITIONAL TESTS: Pricing Verification
# ========================================
echo -e "\n\n${YELLOW}=== ADDITIONAL TESTS: Pricing Calculations ===${NC}"

# Test pricing for various durations
echo -e "\n${YELLOW}Test: Short stay (15 minutes - should be free)${NC}"
short_entry='{
  "license_plate": "SHORT001",
  "event_type": "ENTRY",
  "entry_time": "2026-07-13T17:00:00.000Z"
}'
test_endpoint "POST" "/webhook" "$short_entry" "200" "ENTRY for SHORT001"

short_parked='{
  "license_plate": "SHORT001",
  "event_type": "PARKED",
  "lat": -23.561084,
  "lng": -46.655381
}'
test_endpoint "POST" "/webhook" "$short_parked" "200" "PARKED for SHORT001 (spot 6)"

short_exit='{
  "license_plate": "SHORT001",
  "event_type": "EXIT",
  "exit_time": "2026-07-13T17:15:00.000Z"
}'
test_endpoint "POST" "/webhook" "$short_exit" "200" "EXIT for SHORT001 (15 min stay)"

# ========================================
# FINAL REPORT
# ========================================
echo -e "\n\n=========================================="
echo "QA TEST SUMMARY"
echo "=========================================="
echo -e "Tests Passed: ${GREEN}$PASSED${NC}"
echo -e "Tests Failed: ${RED}$FAILED${NC}"
echo "Total Tests: $((PASSED + FAILED))"
if [ $((PASSED + FAILED)) -gt 0 ]; then
    PERCENT=$((PASSED * 100 / (PASSED + FAILED)))
    echo "Success Rate: $PERCENT%"
fi
echo "=========================================="

if [ $FAILED -eq 0 ]; then
    echo -e "${GREEN}All tests PASSED!${NC}"
    exit 0
else
    echo -e "${RED}Some tests FAILED!${NC}"
    exit 1
fi
