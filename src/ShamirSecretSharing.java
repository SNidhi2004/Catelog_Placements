import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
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
        BigInteger prime = BigInteger.valueOf(Long.MAX_VALUE); // Large prime modulus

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

        // Write output to output.txt
        try (PrintWriter out = new PrintWriter(new FileWriter("output.txt"))) {
            out.println("Reconstructed secret: " + secret);
            System.out.println("Reconstructed secret written to output.txt");
        } catch (IOException e) {
            System.err.println("Error writing to output.txt");
            e.printStackTrace();
        }
    }
}

