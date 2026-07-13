#!/bin/bash

# Simplified QA Tests for Estapar Parking System
BASE_URL="http://localhost:3003"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

PASSED=0
FAILED=0

echo "=========================================="
echo "Estapar Parking System - Simplified QA"
echo "=========================================="

# Helper function
test_request() {
    local desc=$1
    local method=$2
    local endpoint=$3
    local data=$4
    local expect_code=$5

    echo -e "\n${YELLOW}▶ $desc${NC}"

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

    if [ "$http_code" = "$expect_code" ]; then
        echo -e "${GREEN}✓ HTTP $http_code${NC}"
        ((PASSED++))
        echo "$body" | head -c 100
        echo ""
        return 0
    else
        echo -e "${RED}✗ Expected $expect_code, got $http_code${NC}"
        echo "Response: $body"
        ((FAILED++))
        return 1
    fi
}

# ========================================
# TEST 1: Basic Entry/Parked/Exit Flow
# ========================================
echo -e "\n${BLUE}=== TEST 1: Complete Parking Cycle ===${NC}"

test_request "1.1 Vehicle Entry (ZUL0001)" "POST" "/webhook" \
    '{"license_plate":"ZUL0001","event_type":"ENTRY","entry_time":"2026-07-13T10:00:00.000Z"}' \
    "200"

# Using coordinates that should exist in the database
# Sector A, Spot 2: lat = -23.561684 + 0.0002 = -23.561484, lng = -46.655981 + 0.0002 = -46.655781
test_request "1.2 Vehicle Parked (ZUL0001 at Sector A)" "POST" "/webhook" \
    '{"license_plate":"ZUL0001","event_type":"PARKED","lat":-23.561484,"lng":-46.655781}' \
    "200"

test_request "1.3 Vehicle Exit (1 hour later)" "POST" "/webhook" \
    '{"license_plate":"ZUL0001","event_type":"EXIT","exit_time":"2026-07-13T11:00:00.000Z"}' \
    "200"

test_request "1.4 Check Revenue" "GET" "/revenue?date=2026-07-13&sector=A" "" "200"

# ========================================
# TEST 2: Occupancy-Based Pricing
# ========================================
echo -e "\n${BLUE}=== TEST 2: Occupancy-Based Pricing ===${NC}"

# Add multiple vehicles at different occupancy levels
# Sector A has 10 spots

# Vehicle 2 - 10% occupancy
test_request "2.1 Vehicle Entry (ZUL0002)" "POST" "/webhook" \
    '{"license_plate":"ZUL0002","event_type":"ENTRY","entry_time":"2026-07-13T12:00:00.000Z"}' \
    "200"

# Sector A, Spot 4: lat = -23.561684 + 0.0004 = -23.561284, lng = -46.655981 + 0.0004 = -46.655581
test_request "2.2 Vehicle Parked (ZUL0002 at Spot 4, 10% occupancy, gets -10% discount)" "POST" "/webhook" \
    '{"license_plate":"ZUL0002","event_type":"PARKED","lat":-23.561284,"lng":-46.655581}' \
    "200"

# Vehicle 3 - 20% occupancy
test_request "2.3 Vehicle Entry (ZUL0003)" "POST" "/webhook" \
    '{"license_plate":"ZUL0003","event_type":"ENTRY","entry_time":"2026-07-13T13:00:00.000Z"}' \
    "200"

# Sector A, Spot 6: lat = -23.561684 + 0.0006 = -23.561084, lng = -46.655981 + 0.0006 = -46.655381
test_request "2.4 Vehicle Parked (ZUL0003 at Spot 6, 20% occupancy, gets -10% discount)" "POST" "/webhook" \
    '{"license_plate":"ZUL0003","event_type":"PARKED","lat":-23.561084,"lng":-46.655381}' \
    "200"

# Vehicle 4 - 30% occupancy (transitions from discount to normal pricing)
test_request "2.5 Vehicle Entry (ZUL0004)" "POST" "/webhook" \
    '{"license_plate":"ZUL0004","event_type":"ENTRY","entry_time":"2026-07-13T13:30:00.000Z"}' \
    "200"

# Sector A, Spot 8: lat = -23.561684 + 0.0008 = -23.560884, lng = -46.655981 + 0.0008 = -46.655181
test_request "2.6 Vehicle Parked (ZUL0004 at Spot 8, 30% occupancy, normal pricing)" "POST" "/webhook" \
    '{"license_plate":"ZUL0004","event_type":"PARKED","lat":-23.560884,"lng":-46.655181}' \
    "200"

# ========================================
# TEST 3: Edge Cases and Error Handling
# ========================================
echo -e "\n${BLUE}=== TEST 3: Error Handling ===${NC}"

test_request "3.1 Duplicate ENTRY (should fail)" "POST" "/webhook" \
    '{"license_plate":"ZUL0002","event_type":"ENTRY","entry_time":"2026-07-13T14:00:00.000Z"}' \
    "400"

test_request "3.2 PARKED without ENTRY (should fail)" "POST" "/webhook" \
    '{"license_plate":"UNKNOWN99","event_type":"PARKED","lat":-23.561284,"lng":-46.655581}' \
    "404"

test_request "3.3 EXIT without PARKED (should fail)" "POST" "/webhook" \
    '{"license_plate":"UNKNOWN88","event_type":"EXIT","exit_time":"2026-07-13T15:00:00.000Z"}' \
    "404"

test_request "3.4 Invalid event type (should fail)" "POST" "/webhook" \
    '{"license_plate":"INVALID","event_type":"INVALID_TYPE","entry_time":"2026-07-13T16:00:00.000Z"}' \
    "400"

test_request "3.5 Missing required field (should fail)" "POST" "/webhook" \
    '{"license_plate":"MISSING","event_type":"ENTRY"}' \
    "400"

# ========================================
# TEST 4: Sector Closing and Full Garage
# ========================================
echo -e "\n${BLUE}=== TEST 4: Sector Capacity Management ===${NC}"

# Fill Sector B (5 spots)
# Sector B Spot 1: lat = -23.562684 + 0.0001 = -23.562584, lng = -46.656981 + 0.0001 = -46.656881
test_request "4.1a Entry SB1" "POST" "/webhook" \
    '{"license_plate":"SB0001","event_type":"ENTRY","entry_time":"2026-07-13T17:00:00.000Z"}' \
    "200"

test_request "4.1b Parked SB1" "POST" "/webhook" \
    '{"license_plate":"SB0001","event_type":"PARKED","lat":-23.562584,"lng":-46.656881}' \
    "200"

# Sector B Spot 2
test_request "4.2a Entry SB2" "POST" "/webhook" \
    '{"license_plate":"SB0002","event_type":"ENTRY","entry_time":"2026-07-13T17:10:00.000Z"}' \
    "200"

test_request "4.2b Parked SB2" "POST" "/webhook" \
    '{"license_plate":"SB0002","event_type":"PARKED","lat":-23.562484,"lng":-46.656781}' \
    "200"

# Sector B Spot 3
test_request "4.3a Entry SB3" "POST" "/webhook" \
    '{"license_plate":"SB0003","event_type":"ENTRY","entry_time":"2026-07-13T17:20:00.000Z"}' \
    "200"

test_request "4.3b Parked SB3" "POST" "/webhook" \
    '{"license_plate":"SB0003","event_type":"PARKED","lat":-23.562384,"lng":-46.656681}' \
    "200"

# Sector B Spot 4
test_request "4.4a Entry SB4" "POST" "/webhook" \
    '{"license_plate":"SB0004","event_type":"ENTRY","entry_time":"2026-07-13T17:30:00.000Z"}' \
    "200"

test_request "4.4b Parked SB4" "POST" "/webhook" \
    '{"license_plate":"SB0004","event_type":"PARKED","lat":-23.562284,"lng":-46.656581}' \
    "200"

# Sector B Spot 5 (fills sector to 100%)
test_request "4.5a Entry SB5" "POST" "/webhook" \
    '{"license_plate":"SB0005","event_type":"ENTRY","entry_time":"2026-07-13T17:40:00.000Z"}' \
    "200"

test_request "4.5b Parked SB5 (100% full)" "POST" "/webhook" \
    '{"license_plate":"SB0005","event_type":"PARKED","lat":-23.562184,"lng":-46.656481}' \
    "200"

# Now try to park in Sector B when full
test_request "4.6a Try Entry when Sector B full" "POST" "/webhook" \
    '{"license_plate":"FULL001","event_type":"ENTRY","entry_time":"2026-07-13T18:00:00.000Z"}' \
    "409"

# ========================================
# TEST 5: Pricing Details
# ========================================
echo -e "\n${BLUE}=== TEST 5: Pricing Calculations ===${NC}"

# Test 30-minute free parking
test_request "5.1 Entry (30min stay)" "POST" "/webhook" \
    '{"license_plate":"FREE001","event_type":"ENTRY","entry_time":"2026-07-13T18:30:00.000Z"}' \
    "200"

test_request "5.2 Parked (30min stay)" "POST" "/webhook" \
    '{"license_plate":"FREE001","event_type":"PARKED","lat":-23.561084,"lng":-46.655381}' \
    "200"

test_request "5.3 Exit after 30 min (should be free)" "POST" "/webhook" \
    '{"license_plate":"FREE001","event_type":"EXIT","exit_time":"2026-07-13T19:00:00.000Z"}' \
    "200"

# Test 90-minute stay (30 free + 60 billable = 1 hour charge)
test_request "5.4 Entry (90min stay)" "POST" "/webhook" \
    '{"license_plate":"PAID001","event_type":"ENTRY","entry_time":"2026-07-13T19:30:00.000Z"}' \
    "200"

test_request "5.5 Parked (90min stay)" "POST" "/webhook" \
    '{"license_plate":"PAID001","event_type":"PARKED","lat":-23.560884,"lng":-46.655181}' \
    "200"

test_request "5.6 Exit after 90 min" "POST" "/webhook" \
    '{"license_plate":"PAID001","event_type":"EXIT","exit_time":"2026-07-13T21:00:00.000Z"}' \
    "200"

# ========================================
# FINAL REPORT
# ========================================
echo -e "\n${BLUE}=========================================="
echo "FINAL RESULTS"
echo "==========================================${NC}"
echo -e "Passed: ${GREEN}$PASSED${NC}"
echo -e "Failed: ${RED}$FAILED${NC}"
echo "Total:  $((PASSED + FAILED))"

if [ $((PASSED + FAILED)) -gt 0 ]; then
    RATE=$((PASSED * 100 / (PASSED + FAILED)))
    if [ $FAILED -eq 0 ]; then
        echo -e "Success Rate: ${GREEN}100%${NC}"
    else
        echo -e "Success Rate: $RATE%"
    fi
fi

echo "=========================================="

if [ $FAILED -eq 0 ]; then
    echo -e "${GREEN}✓ ALL TESTS PASSED!${NC}"
    exit 0
else
    echo -e "${RED}✗ $FAILED tests failed${NC}"
    exit 1
fi
