package com.libraryhub.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.TestExecutionResult.Status;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.opentest4j.MultipleFailuresError;

/**
 * Writes target/test-summary.html (one row per test case, inline styles so it survives e-mail
 * clients) and prints the same table to the console. Jenkins puts the HTML into the e-mail sent to
 * the collaborator who pushed. Registered through
 * META-INF/services/org.junit.platform.launcher.TestExecutionListener.
 */
public class HtmlSummaryListener implements TestExecutionListener {

    public static final Path HTML = Path.of("target", "test-summary.html");

    private record Row(String suite, String name, String status, long millis, String message) {
    }

    private final Map<String, Instant> started = new ConcurrentHashMap<>();
    private final List<Row> rows = java.util.Collections.synchronizedList(new ArrayList<>());
    private TestPlan plan;

    @Override
    public void testPlanExecutionStarted(TestPlan testPlan) {
        this.plan = testPlan;
    }

    @Override
    public void executionStarted(TestIdentifier id) {
        if (id.isTest()) started.put(id.getUniqueId(), Instant.now());
    }

    @Override
    public void executionSkipped(TestIdentifier id, String reason) {
        if (id.isTest()) rows.add(new Row(suiteOf(id), id.getDisplayName(), "SKIPPED", 0, reason));
    }

    @Override
    public void executionFinished(TestIdentifier id, TestExecutionResult result) {
        if (!id.isTest()) return;
        Instant start = started.getOrDefault(id.getUniqueId(), Instant.now());
        long millis = Duration.between(start, Instant.now()).toMillis();
        String status = switch (result.getStatus()) {
            case SUCCESSFUL -> "PASSED";
            case ABORTED -> "SKIPPED";
            case FAILED -> "FAILED";
        };
        String message = result.getStatus() == Status.SUCCESSFUL ? ""
                : result.getThrowable().map(HtmlSummaryListener::describe).orElse("");
        rows.add(new Row(suiteOf(id), id.getDisplayName(), status, millis, message));
    }

    @Override
    public void testPlanExecutionFinished(TestPlan testPlan) {
        List<Row> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparing(Row::name));
        long passed = sorted.stream().filter(r -> r.status.equals("PASSED")).count();
        long failed = sorted.stream().filter(r -> r.status.equals("FAILED")).count();
        long skipped = sorted.size() - passed - failed;

        printConsole(sorted, passed, failed, skipped);
        try {
            Files.createDirectories(HTML.getParent());
            Files.writeString(HTML, html(sorted, passed, failed, skipped), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not write " + HTML + ": " + e.getMessage());
        }
    }

    private String suiteOf(TestIdentifier id) {
        if (plan == null) return "";
        return plan.getParent(id).map(TestIdentifier::getDisplayName).orElse("");
    }

    /** One readable line; assertAll() wraps its failures, so report the first real one. */
    private static String describe(Throwable t) {
        if (t instanceof MultipleFailuresError multiple && !multiple.getFailures().isEmpty()) {
            int count = multiple.getFailures().size();
            String first = describe(multiple.getFailures().get(0));
            return count == 1 ? first : first + " (+" + (count - 1) + " more)";
        }
        return firstLine(t.getMessage() == null ? t.toString() : t.getMessage());
    }

    private static String firstLine(String text) {
        String line = text.strip().lines().findFirst().orElse("");
        return line.length() > 220 ? line.substring(0, 217) + "..." : line;
    }

    private static void printConsole(List<Row> rows, long passed, long failed, long skipped) {
        String bar = "-".repeat(100);
        System.out.println();
        System.out.println(bar);
        System.out.printf("LibraryHub Selenium results against %s%n", TestConfig.BASE_URL);
        System.out.println(bar);
        for (Row r : rows) {
            System.out.printf("%-8s %-82s %6.1fs%n", r.status, truncate(r.name, 82), r.millis / 1000.0);
            if (!r.message.isEmpty()) System.out.println("         -> " + r.message);
        }
        System.out.println(bar);
        System.out.printf("Total %d | Passed %d | Failed %d | Skipped %d%n", rows.size(), passed, failed, skipped);
        System.out.println(bar);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String html(List<Row> rows, long passed, long failed, long skipped) {
        String when = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss z")
                .format(Instant.now().atZone(ZoneId.systemDefault()));
        String verdict = failed == 0 ? "ALL TESTS PASSED" : failed + " TEST(S) FAILED";
        String colour = failed == 0 ? "#15803d" : "#b91c1c";

        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"font-family:Segoe UI,Arial,sans-serif;font-size:13px;color:#1c2333\">\n");
        sb.append("<h3 style=\"margin:0 0 6px;color:").append(colour).append("\">Selenium test results: ")
                .append(verdict).append("</h3>\n");
        sb.append("<p style=\"margin:0 0 8px\">Target <code>").append(esc(TestConfig.BASE_URL))
                .append("</code> &middot; headless Chrome &middot; ").append(esc(when)).append("</p>\n");
        sb.append("<p style=\"margin:0 0 10px\"><b>Total ").append(rows.size())
                .append("</b> &nbsp;|&nbsp; <span style=\"color:#15803d\"><b>Passed ").append(passed)
                .append("</b></span> &nbsp;|&nbsp; <span style=\"color:#b91c1c\"><b>Failed ").append(failed)
                .append("</b></span> &nbsp;|&nbsp; Skipped ").append(skipped).append("</p>\n");
        sb.append("<table cellpadding=\"6\" style=\"border-collapse:collapse;border:1px solid #dfe4ee\">\n");
        sb.append("<tr style=\"background:#1f3a68;color:#fff;text-align:left\"><th>#</th><th>Test case</th>")
                .append("<th>Suite</th><th>Result</th><th>Time</th></tr>\n");
        int n = 0;
        for (Row r : rows) {
            n++;
            String bg = n % 2 == 0 ? "#f5f7fb" : "#ffffff";
            String c = switch (r.status) {
                case "PASSED" -> "#15803d";
                case "FAILED" -> "#b91c1c";
                default -> "#a16207";
            };
            sb.append("<tr style=\"background:").append(bg).append(";border-top:1px solid #dfe4ee\">")
                    .append("<td>").append(n).append("</td>")
                    .append("<td>").append(esc(r.name));
            if (!r.message.isEmpty()) {
                sb.append("<br><span style=\"color:#b91c1c;font-size:12px\">").append(esc(r.message)).append("</span>");
            }
            sb.append("</td><td>").append(esc(r.suite)).append("</td>")
                    .append("<td style=\"color:").append(c).append(";font-weight:bold\">").append(r.status).append("</td>")
                    .append("<td>").append(String.format("%.1f s", r.millis / 1000.0)).append("</td></tr>\n");
        }
        sb.append("</table>\n</div>\n");
        return sb.toString();
    }
}
