// import com.google.gson.Gson;
// import com.google.gson.JsonObject;
// import com.google.gson.JsonElement;

// import java.io.FileReader;
// import java.io.IOException;
// import java.io.FileWriter;
// import java.math.BigInteger;
// import java.util.*;

// public class ShamirSecretSharing {

//     static class Point {
//         BigInteger x, y;

//         Point(BigInteger x, BigInteger y) {
//             this.x = x;
//             this.y = y;
//         }
//     }

//     public static BigInteger decodeYValue(String base, String value) {
//         return new BigInteger(value, Integer.parseInt(base));
//     }

//     // Lagrange interpolation at x = 0 to get the constant term of the polynomial
//     public static BigInteger lagrangeInterpolation(List<Point> points) {
//         BigInteger result = BigInteger.ZERO;

//         for (int j = 0; j < points.size(); j++) {
//             Point pj = points.get(j);
//             BigInteger numerator = BigInteger.ONE;
//             BigInteger denominator = BigInteger.ONE;

//             for (int m = 0; m < points.size(); m++) {
//                 if (m != j) {
//                     Point pm = points.get(m);
//                     numerator = numerator.multiply(pm.x.negate()); // (0 - x_m)
//                     denominator = denominator.multiply(pj.x.subtract(pm.x)); // (x_j - x_m)
//                 }
//             }

//             BigInteger termNumerator = pj.y.multiply(numerator);

//             if (!termNumerator.mod(denominator).equals(BigInteger.ZERO)) {
//                 throw new ArithmeticException("Non-exact division occurred. Invalid or tampered data.");
//             }

//             BigInteger term = termNumerator.divide(denominator);
//             result = result.add(term);
//         }

//         return result;
//     }

//     // Read JSON and solve secret with combination filtering
//     public static BigInteger solveTestCase(String filePath) throws IOException {
//         Gson gson = new Gson();
//         JsonObject data = gson.fromJson(new FileReader(filePath), JsonObject.class);

//         JsonObject keys = data.getAsJsonObject("keys");
//         int n = keys.get("n").getAsInt();
//         int k = keys.get("k").getAsInt();

//         List<Point> allPoints = new ArrayList<>();

//         for (Map.Entry<String, JsonElement> entry : data.entrySet()) {
//             String key = entry.getKey();
//             if (!key.equals("keys")) {
//                 JsonObject obj = entry.getValue().getAsJsonObject();
//                 String base = obj.get("base").getAsString();
//                 String value = obj.get("value").getAsString();

//                 BigInteger x = new BigInteger(key);
//                 BigInteger y = decodeYValue(base, value);
//                 allPoints.add(new Point(x, y));
//             }
//         }

//         // Optional: sort to have consistent combinations
//         allPoints.sort(Comparator.comparing(p -> p.x));

//         // Try all combinations of size k to avoid tampered data
//         Map<BigInteger, Integer> frequencyMap = new HashMap<>();
//         BigInteger finalSecret = null;
//         int maxFreq = 0;

//         List<List<Point>> combinations = generateCombinations(allPoints, k);

//         for (List<Point> subset : combinations) {
//             try {
//                 BigInteger secret = lagrangeInterpolation(subset);
//                 frequencyMap.put(secret, frequencyMap.getOrDefault(secret, 0) + 1);

//                 if (frequencyMap.get(secret) > maxFreq) {
//                     maxFreq = frequencyMap.get(secret);
//                     finalSecret = secret;
//                 }
//             } catch (ArithmeticException e) {
//                 // skip invalid subset
//             }
//         }

//         return finalSecret;
//     }

//     // Generate all combinations of size k
//     public static List<List<Point>> generateCombinations(List<Point> list, int k) {
//         List<List<Point>> result = new ArrayList<>();
//         generateHelper(list, k, 0, new ArrayList<>(), result);
//         return result;
//     }

//     private static void generateHelper(List<Point> list, int k, int index, List<Point> current, List<List<Point>> result) {
//         if (current.size() == k) {
//             result.add(new ArrayList<>(current));
//             return;
//         }
//         for (int i = index; i < list.size(); i++) {
//             current.add(list.get(i));
//             generateHelper(list, k, i + 1, current, result);
//             current.remove(current.size() - 1);
//         }
//     }

//     public static void main(String[] args) {
//         try {
//             BigInteger secret1 = solveTestCase("sample_test_case.json");
//             System.out.println("Secret 1: " + secret1);

//             BigInteger secret2 = solveTestCase("second_test_case.json");
//             System.out.println("Secret 2: " + secret2);

//             FileWriter writer = new FileWriter("output.txt");
//             writer.write("Secret 1: " + secret1 + "\n");
//             writer.write("Secret 2: " + secret2 + "\n");
//             writer.close();
//         } catch (Exception e) {
//             e.printStackTrace();
//         }
//     }
// }

import java.io.FileReader;
import java.io.IOException;
import java.math.BigInteger;
import java.util.*;
import com.google.gson.*;

public class ShamirSecretSharing {

    static class Point {
        int x;
        BigInteger y;

        Point(int x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }

    private static List<Point> solveTestCase(String filePath) {
        List<Point> points = new ArrayList<>();

        try (FileReader reader = new FileReader(filePath)) {
            Gson gson = new Gson();
            JsonObject data = gson.fromJson(reader, JsonObject.class);
            JsonObject pointsJson = data.getAsJsonObject("points");

            for (Map.Entry<String, JsonElement> entry : pointsJson.entrySet()) {
                int x = Integer.parseInt(entry.getKey());
                JsonObject pointObj = entry.getValue().getAsJsonObject();
                int base = Integer.parseInt(pointObj.get("base").getAsString());
                String valueStr = pointObj.get("value").getAsString();
                BigInteger y = new BigInteger(valueStr, base);
                points.add(new Point(x, y));
            }

        } catch (IOException e) {
            System.err.println("Error reading file: " + filePath);
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unexpected error while parsing file: " + filePath);
            e.printStackTrace();
        }

        return points;
    }

    private static BigInteger reconstructSecret(List<Point> points, int k) {
        BigInteger secret = BigInteger.ZERO;
        BigInteger prime = BigInteger.valueOf(Long.MAX_VALUE); // Large enough prime modulus

        for (int i = 0; i < k; i++) {
            BigInteger xi = BigInteger.valueOf(points.get(i).x);
            BigInteger yi = points.get(i).y;

            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;

            for (int j = 0; j < k; j++) {
                if (i != j) {
                    BigInteger xj = BigInteger.valueOf(points.get(j).x);
                    numerator = numerator.multiply(xj.negate()).mod(prime);
                    denominator = denominator.multiply(xi.subtract(xj)).mod(prime);
                }
            }

            BigInteger li = numerator.multiply(denominator.modInverse(prime)).mod(prime);
            secret = secret.add(yi.multiply(li)).mod(prime);
        }

        return secret;
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java -cp gson-2.10.jar;. ShamirSecretSharing <testcase.json>");
            return;
        }

        String filePath = args[0];
        List<Point> points = solveTestCase(filePath);

        if (points == null || points.size() == 0) {
            System.out.println("No points found in input.");
            return;
        }

        int k;
        try (FileReader reader = new FileReader(filePath)) {
            Gson gson = new Gson();
            JsonObject data = gson.fromJson(reader, JsonObject.class);
            JsonObject keys = data.getAsJsonObject("keys");
            k = keys.get("k").getAsInt();
        } catch (Exception e) {
            System.err.println("Error extracting k value.");
            e.printStackTrace();
            return;
        }

        if (points.size() < k) {
            System.out.println("Not enough points to reconstruct the secret.");
            return;
        }

        BigInteger secret = reconstructSecret(points, k);
        System.out.println("Reconstructed secret: " + secret);
    }
}
