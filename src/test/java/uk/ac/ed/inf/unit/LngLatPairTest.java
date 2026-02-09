package uk.ac.ed.inf.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.ac.ed.inf.handler.LngLatPair;
import uk.ac.ed.inf.ilp.data.LngLat;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for LngLatPair class.
 * Tests the hashCode() and equals() methods used for path caching.
 */
@DisplayName("LngLatPair Unit Tests")
class LngLatPairTest {

    private static final double APPLETON_LNG = -3.186874;
    private static final double APPLETON_LAT = 55.944494;
    private static final double RESTAURANT_LNG = -3.1912869215011597;
    private static final double RESTAURANT_LAT = 55.945535152517735;

    // ==================== Constructor Tests ====================

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should create LngLatPair with valid start and end coordinates")
        void testConstructor_validCoordinates_createsInstance() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);

            LngLatPair pair = new LngLatPair(start, end);

            assertThat(pair).isNotNull();
        }

        @Test
        @DisplayName("Should create LngLatPair with same start and end coordinates")
        void testConstructor_sameStartAndEnd_createsInstance() {
            LngLat point = new LngLat(APPLETON_LNG, APPLETON_LAT);

            LngLatPair pair = new LngLatPair(point, point);

            assertThat(pair).isNotNull();
        }
    }

    // ==================== Equals Tests ====================

    @Nested
    @DisplayName("equals() Method Tests")
    class EqualsTests {

        @Test
        @DisplayName("Reflexive: x.equals(x) should return true")
        void testEquals_reflexive_returnsTrue() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLatPair pair = new LngLatPair(start, end);

            assertThat(pair.equals(pair)).isTrue();
        }

        @Test
        @DisplayName("Symmetric: x.equals(y) should equal y.equals(x)")
        void testEquals_symmetric_returnsConsistent() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLatPair pair1 = new LngLatPair(start, end);
            LngLatPair pair2 = new LngLatPair(start, end);

            assertThat(pair1.equals(pair2)).isTrue();
            assertThat(pair2.equals(pair1)).isTrue();
        }

        @Test
        @DisplayName("Transitive: if x.equals(y) and y.equals(z), then x.equals(z)")
        void testEquals_transitive_returnsConsistent() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLatPair pair1 = new LngLatPair(start, end);
            LngLatPair pair2 = new LngLatPair(start, end);
            LngLatPair pair3 = new LngLatPair(start, end);

            assertThat(pair1.equals(pair2)).isTrue();
            assertThat(pair2.equals(pair3)).isTrue();
            assertThat(pair1.equals(pair3)).isTrue();
        }

        @Test
        @DisplayName("Should return false when comparing with null")
        void testEquals_null_returnsFalse() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLatPair pair = new LngLatPair(start, end);

            assertThat(pair.equals(null)).isFalse();
        }

        @Test
        @DisplayName("Should return false when comparing with different class")
        void testEquals_differentClass_returnsFalse() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLatPair pair = new LngLatPair(start, end);

            assertThat(pair.equals("not a LngLatPair")).isFalse();
            assertThat(pair.equals(Integer.valueOf(42))).isFalse();
        }

        @Test
        @DisplayName("Should return false when start coordinates differ")
        void testEquals_differentStart_returnsFalse() {
            LngLat start1 = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat start2 = new LngLat(APPLETON_LNG + 0.001, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);

            LngLatPair pair1 = new LngLatPair(start1, end);
            LngLatPair pair2 = new LngLatPair(start2, end);

            assertThat(pair1.equals(pair2)).isFalse();
        }

        @Test
        @DisplayName("Should return false when end coordinates differ")
        void testEquals_differentEnd_returnsFalse() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end1 = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLat end2 = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT + 0.001);

            LngLatPair pair1 = new LngLatPair(start, end1);
            LngLatPair pair2 = new LngLatPair(start, end2);

            assertThat(pair1.equals(pair2)).isFalse();
        }

        @Test
        @DisplayName("Should return false when start and end are swapped")
        void testEquals_swappedStartEnd_returnsFalse() {
            LngLat point1 = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat point2 = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);

            LngLatPair pair1 = new LngLatPair(point1, point2);
            LngLatPair pair2 = new LngLatPair(point2, point1);

            assertThat(pair1.equals(pair2)).isFalse();
        }

        @ParameterizedTest(name = "Different coordinates: start=({0},{1}), end=({2},{3})")
        @CsvSource({
                "-3.186874, 55.944494, -3.191287, 55.945535",
                "-3.200000, 55.950000, -3.180000, 55.940000",
                "0.0, 0.0, 1.0, 1.0"
        })
        @DisplayName("Equal pairs with same coordinates should be equal")
        void testEquals_sameCoordinates_returnsTrue(double startLng, double startLat,
                                                     double endLng, double endLat) {
            LngLat start = new LngLat(startLng, startLat);
            LngLat end = new LngLat(endLng, endLat);

            LngLatPair pair1 = new LngLatPair(start, end);
            LngLatPair pair2 = new LngLatPair(new LngLat(startLng, startLat),
                    new LngLat(endLng, endLat));

            assertThat(pair1.equals(pair2)).isTrue();
        }
    }

    // ==================== HashCode Tests ====================

    @Nested
    @DisplayName("hashCode() Method Tests")
    class HashCodeTests {

        @Test
        @DisplayName("Consistent: hashCode should return same value on multiple calls")
        void testHashCode_consistent_returnsSameValue() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLatPair pair = new LngLatPair(start, end);

            int hash1 = pair.hashCode();
            int hash2 = pair.hashCode();
            int hash3 = pair.hashCode();

            assertThat(hash1).isEqualTo(hash2).isEqualTo(hash3);
        }

        @Test
        @DisplayName("Equal objects should have equal hash codes")
        void testHashCode_equalObjects_equalHashCodes() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);

            LngLatPair pair1 = new LngLatPair(start, end);
            LngLatPair pair2 = new LngLatPair(new LngLat(APPLETON_LNG, APPLETON_LAT),
                    new LngLat(RESTAURANT_LNG, RESTAURANT_LAT));

            assertThat(pair1.hashCode()).isEqualTo(pair2.hashCode());
        }

        @Test
        @DisplayName("Different pairs with distinct coordinates should have different hash codes")
        void testHashCode_differentPairs_differentHashCodes() {
            LngLat point1 = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat point2 = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLat point3 = new LngLat(-3.2000, 55.9500); // Different point

            LngLatPair pair1 = new LngLatPair(point1, point2);
            LngLatPair pair2 = new LngLatPair(point1, point3);

            // Different end points should produce different hashes
            assertThat(pair1.hashCode()).isNotEqualTo(pair2.hashCode());
        }

        @Test
        @DisplayName("Swapped start/end may have same hash due to XOR (known limitation)")
        void testHashCode_swappedPairs_mayHaveSameHash() {
            // Note: XOR-based hash (start.hashCode() ^ end.hashCode()) is symmetric
            // so swapped pairs will have the same hash code. This is a known limitation
            // but equals() correctly distinguishes them.
            LngLat point1 = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat point2 = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);

            LngLatPair pair1 = new LngLatPair(point1, point2);
            LngLatPair pair2 = new LngLatPair(point2, point1);

            // These are different pairs (equals returns false)
            assertThat(pair1.equals(pair2)).isFalse();
            // But hash code may be the same due to XOR symmetry - this is acceptable
            // as long as equals() works correctly
        }

        @Test
        @DisplayName("HashCode should work correctly with HashMap")
        void testHashCode_worksWithHashMap() {
            LngLat start = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat end = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);

            LngLatPair pair1 = new LngLatPair(start, end);
            LngLatPair pair2 = new LngLatPair(new LngLat(APPLETON_LNG, APPLETON_LAT),
                    new LngLat(RESTAURANT_LNG, RESTAURANT_LAT));

            Map<LngLatPair, String> map = new HashMap<>();
            map.put(pair1, "test-value");

            // pair2 should be able to retrieve the value stored with pair1
            assertThat(map.get(pair2)).isEqualTo("test-value");
        }

        @Test
        @DisplayName("Multiple pairs should be distinguishable in HashMap")
        void testHashCode_multiplePairsInHashMap() {
            LngLat appleton = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat restaurant1 = new LngLat(RESTAURANT_LNG, RESTAURANT_LAT);
            LngLat restaurant2 = new LngLat(-3.1940174102783203, 55.94390696616939);

            LngLatPair toRest1 = new LngLatPair(appleton, restaurant1);
            LngLatPair toRest2 = new LngLatPair(appleton, restaurant2);
            LngLatPair fromRest1 = new LngLatPair(restaurant1, appleton);

            Map<LngLatPair, String> cache = new HashMap<>();
            cache.put(toRest1, "path-to-restaurant1");
            cache.put(toRest2, "path-to-restaurant2");
            cache.put(fromRest1, "path-from-restaurant1");

            assertThat(cache).hasSize(3);
            assertThat(cache.get(toRest1)).isEqualTo("path-to-restaurant1");
            assertThat(cache.get(toRest2)).isEqualTo("path-to-restaurant2");
            assertThat(cache.get(fromRest1)).isEqualTo("path-from-restaurant1");
        }
    }

    // ==================== Edge Cases ====================

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Should handle zero coordinates")
        void testEdgeCase_zeroCoordinates() {
            LngLat zero = new LngLat(0.0, 0.0);
            LngLat nonZero = new LngLat(1.0, 1.0);

            LngLatPair pair1 = new LngLatPair(zero, nonZero);
            LngLatPair pair2 = new LngLatPair(zero, nonZero);

            assertThat(pair1.equals(pair2)).isTrue();
            assertThat(pair1.hashCode()).isEqualTo(pair2.hashCode());
        }

        @Test
        @DisplayName("Should handle negative coordinates")
        void testEdgeCase_negativeCoordinates() {
            LngLat negative = new LngLat(-180.0, -90.0);
            LngLat positive = new LngLat(180.0, 90.0);

            LngLatPair pair = new LngLatPair(negative, positive);

            assertThat(pair).isNotNull();
            assertThat(pair.hashCode()).isNotNull();
        }

        @Test
        @DisplayName("Should handle very small coordinate differences")
        void testEdgeCase_smallDifferences() {
            LngLat point1 = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLat point2 = new LngLat(APPLETON_LNG + 0.000001, APPLETON_LAT);

            LngLatPair pair1 = new LngLatPair(point1, point1);
            LngLatPair pair2 = new LngLatPair(point1, point2);

            // These should be different pairs
            assertThat(pair1.equals(pair2)).isFalse();
        }

        @Test
        @DisplayName("Same LngLat instance for start and end")
        void testEdgeCase_sameInstance() {
            LngLat point = new LngLat(APPLETON_LNG, APPLETON_LAT);
            LngLatPair pair = new LngLatPair(point, point);

            assertThat(pair.equals(pair)).isTrue();
            assertThat(pair.hashCode()).isEqualTo(pair.hashCode());
        }
    }
}
