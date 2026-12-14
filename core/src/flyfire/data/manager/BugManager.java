package flyfire.data.manager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.badlogic.gdx.Gdx;

/**
 * Trung tâm ghi nhận lỗi runtime và xuất báo cáo crash tự động ({@code bug0.md}, {@code bug1.md}, ...),
 * tách biệt hoàn toàn khỏi {@link flyfire.data.manager.Manager} (chuyên quản lý nạp tài nguyên).
 */
public final class BugManager {

    public static final String DEFAULT_REPORT_DIR_NAME = "report bug";
    public static final String ERROR_TEXTURE_PATH = "texture/error16x16.png";

    private static final Pattern BUG_FILE_PATTERN = Pattern.compile("^bug(\\d+)\\.md$");

    private static final Object LOCK = new Object();
    private static final Set<String> reportedBugKeys = new LinkedHashSet<String>();
    private static final List<String> reportedTextureBugs = new ArrayList<String>();
    private static final List<String> reportedRuntimeLogs = new ArrayList<String>();
    private static final Map<Throwable, File> recordedCrashFiles = new IdentityHashMap<Throwable, File>();

    private static volatile String activeScreenName = "Startup";
    private static volatile boolean handlerInstalled = false;
    private static File customReportDir = null;

    private BugManager() {
    }

    /**
     * Cài đặt bộ bắt ngoại lệ toàn cục (UncaughtExceptionHandler) cho mọi thread.
     * An toàn khi gọi nhiều lần.
     */
    public static void installUncaughtExceptionHandler() {
        synchronized (LOCK) {
            if (handlerInstalled) {
                return;
            }
            handlerInstalled = true;
            final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread thread, Throwable throwable) {
                    String threadName = thread != null ? thread.getName() : "unknown-thread";
                    writeCrashReport("UncaughtException (" + threadName + ")", throwable);
                    if (previous != null) {
                        previous.uncaughtException(thread, throwable);
                    } else if (throwable != null) {
                        throwable.printStackTrace(System.err);
                    }
                }
            });
        }
    }

    public static void setActiveScreenName(String screenName) {
        if (screenName != null && !screenName.trim().isEmpty()) {
            activeScreenName = screenName.trim();
        }
    }

    public static String getActiveScreenName() {
        return activeScreenName;
    }

    /**
     * Cho phép chỉ định thư mục xuất báo cáo (hữu ích cho test hoặc launcher tùy biến).
     */
    public static void setReportDirectory(File directory) {
        synchronized (LOCK) {
            customReportDir = directory;
        }
    }

    public static File getReportDirectory() {
        synchronized (LOCK) {
            if (customReportDir != null) {
                return customReportDir;
            }
            return new File(DEFAULT_REPORT_DIR_NAME);
        }
    }

    public static void reportTextureBug(String path, String reason) {
        String safePath = (path != null && !path.isEmpty()) ? path : "<unknown>";
        String safeReason = (reason != null && !reason.isEmpty()) ? reason : "Unknown texture error";
        String key = safePath + "|" + safeReason;

        String message = "[TEXTURE BUG] '" + safePath + "' (" + safeReason + ") -> fallback: " + ERROR_TEXTURE_PATH;
        synchronized (LOCK) {
            if (!reportedBugKeys.add(key)) {
                return;
            }
            reportedTextureBugs.add(message);
            reportedRuntimeLogs.add(timestamp() + " " + message);
        }

        if (Gdx.app != null) {
            Gdx.app.error("TextureBug", message);
        } else {
            System.err.println(message);
        }
    }

    public static void reportRuntimeBug(String category, String message) {
        String safeCategory = (category != null && !category.trim().isEmpty()) ? category.trim() : "RuntimeBug";
        String safeMessage = (message != null && !message.trim().isEmpty()) ? message.trim() : "<empty>";
        String entry = "[" + safeCategory + "] " + safeMessage;

        synchronized (LOCK) {
            reportedRuntimeLogs.add(timestamp() + " " + entry);
        }

        if (Gdx.app != null) {
            Gdx.app.error(safeCategory, safeMessage);
        } else {
            System.err.println(entry);
        }
    }

    public static List<String> getReportedTextureBugs() {
        synchronized (LOCK) {
            return Collections.unmodifiableList(new ArrayList<String>(reportedTextureBugs));
        }
    }

    public static List<String> getReportedRuntimeLogs() {
        synchronized (LOCK) {
            return Collections.unmodifiableList(new ArrayList<String>(reportedRuntimeLogs));
        }
    }

    public static void clearReportedBugs() {
        synchronized (LOCK) {
            reportedBugKeys.clear();
            reportedTextureBugs.clear();
            reportedRuntimeLogs.clear();
            recordedCrashFiles.clear();
        }
    }

    /**
     * Ghi file {@code bug0.md}, {@code bug1.md}, ... vào thư mục báo cáo khi gặp crash.
     * Nếu cùng một exception (hoặc cause của nó) đã được ghi trước đó trong chuỗi try/catch, trả về file cũ để tránh trùng lặp.
     */
    public static File writeCrashReport(String context, Throwable throwable) {
        synchronized (LOCK) {
            File existing = findAlreadyRecordedFile(throwable);
            if (existing != null) {
                return existing;
            }

            File dir = getReportDirectory();
            if (!dir.exists() && !dir.mkdirs()) {
                System.err.println("[BugManager] Cannot create report directory: " + dir.getAbsolutePath());
                return null;
            }

            int nextIndex = findNextBugIndex(dir);
            File reportFile = new File(dir, "bug" + nextIndex + ".md");
            while (reportFile.exists()) {
                nextIndex++;
                reportFile = new File(dir, "bug" + nextIndex + ".md");
            }

            String content = buildMarkdownReport(nextIndex, context, throwable);
            PrintWriter writer = null;
            try {
                writer = new PrintWriter(
                    new OutputStreamWriter(new FileOutputStream(reportFile), StandardCharsets.UTF_8)
                );
                writer.print(content);
                writer.flush();

                if (throwable != null) {
                    recordedCrashFiles.put(throwable, reportFile);
                }
                System.err.println("[BugManager] Crash report written to: " + reportFile.getAbsolutePath());
                return reportFile;
            } catch (Throwable writeError) {
                System.err.println("[BugManager] Failed to write crash report: " + writeError.getMessage());
                return null;
            } finally {
                if (writer != null) {
                    writer.close();
                }
            }
        }
    }

    private static File findAlreadyRecordedFile(Throwable throwable) {
        Throwable cur = throwable;
        int guard = 0;
        while (cur != null && guard < 16) {
            File found = recordedCrashFiles.get(cur);
            if (found != null) {
                if (throwable != cur) {
                    recordedCrashFiles.put(throwable, found);
                }
                return found;
            }
            cur = cur.getCause();
            guard++;
        }
        return null;
    }

    private static int findNextBugIndex(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            return 0;
        }
        int maxIndex = -1;
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            Matcher matcher = BUG_FILE_PATTERN.matcher(file.getName());
            if (matcher.matches()) {
                try {
                    int idx = Integer.parseInt(matcher.group(1));
                    if (idx > maxIndex) {
                        maxIndex = idx;
                    }
                } catch (NumberFormatException ignored) {
                    // Bỏ qua tên file có số vượt phạm vi int
                }
            }
        }
        return maxIndex + 1;
    }

    private static String buildMarkdownReport(int bugIndex, String context, Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        String safeContext = (context != null && !context.trim().isEmpty()) ? context.trim() : "Unknown";
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
        long maxMb = rt.maxMemory() / (1024L * 1024L);

        sb.append("# Bug Report #").append(bugIndex).append('\n');
        sb.append('\n');
        sb.append("- **Thời gian:** ").append(timestamp()).append('\n');
        sb.append("- **Ngữ cảnh:** `").append(safeContext).append("`\n");
        sb.append("- **Màn hình hiện tại:** `").append(activeScreenName).append("`\n");
        sb.append("- **Hệ điều hành:** ").append(System.getProperty("os.name", "unknown"))
          .append(" (").append(System.getProperty("os.arch", "unknown")).append(")\n");
        sb.append("- **Java:** ").append(System.getProperty("java.version", "unknown")).append('\n');
        sb.append("- **Bộ nhớ JVM:** ").append(usedMb).append(" MB / ").append(maxMb).append(" MB\n");
        sb.append("- **Thư mục làm việc:** `").append(new File(".").getAbsolutePath()).append("`\n");
        sb.append('\n');

        sb.append("## Ngoại Lệ (Exception)\n");
        if (throwable != null) {
            sb.append("- **Loại:** `").append(throwable.getClass().getName()).append("`\n");
            sb.append("- **Thông điệp:** ").append(throwable.getMessage() != null ? throwable.getMessage() : "(null)").append('\n');
            sb.append('\n');
            sb.append("```java\n");
            sb.append(formatStackTrace(throwable));
            sb.append("```\n");
        } else {
            sb.append("- Không có đối tượng Throwable đi kèm.\n");
        }
        sb.append('\n');

        sb.append("## Log Lỗi Runtime Trong Phiên\n");
        if (reportedRuntimeLogs.isEmpty()) {
            sb.append("- Không ghi nhận lỗi texture/runtime trước thời điểm crash.\n");
        } else {
            for (String log : reportedRuntimeLogs) {
                sb.append("- ").append(log).append('\n');
            }
        }
        return sb.toString();
    }

    private static String formatStackTrace(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }

    private static String timestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
    }
}
