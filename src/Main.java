import java.io.*;
import java.net.URL;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final String fileUrls = "url.txt";
    private static final String downloadPath = "downloads/";

    private static final String[] DEMO_URLS = {
            "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            "https://avatars.mds.yandex.net/i?id=cebd5284a8829e139105cfb3b0facd5c_l-9068519-images-thumbs&n=13"
    };

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println(" Universal Downloader ");
        System.out.println("1. Скачать из файла url.txt");
        System.out.println("2. Скачать демо-файлы (музыка + картинки)");
        System.out.println("3. Ввести ссылки вручную");
        System.out.print("Выберите опцию: ");

        try {
            int choice = scanner.nextInt();
            scanner.nextLine(); // очистка буфера

            List<String> urlsToDownload = new ArrayList<>();

            switch (choice) {
                case 1:
                    urlsToDownload = readUrlsFromFile();
                    break;
                case 2:
                    urlsToDownload = getDemoUrls();
                    break;
                case 3:
                    urlsToDownload = getManualUrls(scanner);
                    break;
                default:
                    System.out.println("Неверный выбор, используем демо-ссылки");
                    urlsToDownload = getDemoUrls();
            }

            if (urlsToDownload.isEmpty()) {
                System.out.println("Нет ссылок для скачивания!");
                return;
            }

            downloadAllFiles(urlsToDownload);

        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }

    private static List<String> readUrlsFromFile() {
        List<String> urls = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(fileUrls))) {
            String url;
            while ((url = reader.readLine()) != null) {
                if (!url.trim().isEmpty()) {
                    urls.add(url.trim());
                }
            }
            System.out.println("Прочитано " + urls.size() + " ссылок из файла");
        } catch (IOException e) {
            System.out.println("Ошибка чтения файла: " + e.getMessage());
        }
        return urls;
    }

    private static List<String> getDemoUrls() {
        List<String> urls = new ArrayList<>();
        for (String url : DEMO_URLS) {
            urls.add(url);
        }
        System.out.println("Используется " + urls.size() + " демо-ссылок");
        return urls;
    }

    private static List<String> getManualUrls(Scanner scanner) {
        List<String> urls = new ArrayList<>();
        System.out.println("Введите ссылки (каждая с новой строки, пустая строка для завершения):");

        while (true) {
            System.out.print("Ссылка " + (urls.size() + 1) + ": ");
            String url = scanner.nextLine().trim();

            if (url.isEmpty()) {
                break;
            }

            if (isValidUrl(url)) {
                urls.add(url);
            } else {
                System.out.println("Неверный формат URL, пропускаем...");
            }
        }

        System.out.println("Добавлено " + urls.size() + " ссылок");
        return urls;
    }

    private static void downloadAllFiles(List<String> urls) {
        try {
            Files.createDirectories(Paths.get(downloadPath));
            int successCount = 0;
            int total = urls.size();

            System.out.println("\nНачинаем загрузку " + total + " файлов...\n");

            for (int i = 0; i < urls.size(); i++) {
                String url = urls.get(i);
                String fileName = generateFileName(url, i);
                String savePath = downloadPath + fileName;

                System.out.print("[" + (i + 1) + "/" + total + "] " + fileName + "... ");

                if (downloadFile(url, savePath)) {
                    System.out.println("✓ УСПЕХ");
                    successCount++;
                } else {
                    System.out.println("✗ ОШИБКА");
                }
            }

            System.out.println("\n=== РЕЗУЛЬТАТ ===");
            System.out.println("Успешно: " + successCount + " из " + total);
            System.out.println("Файлы сохранены в папку: " + new File(downloadPath).getAbsolutePath());

        } catch (IOException e) {
            System.out.println("Ошибка создания папки: " + e.getMessage());
        }
    }

    private static boolean downloadFile(String url, String savePath) {
        try {
            saveFromUrlWithNIO(url, savePath);
            return true;
        } catch (IOException e) {
            System.out.print("(" + e.getMessage() + ")");
            return false;
        }
    }

    private static void saveFromUrlWithNIO(String strUrl, String strFile) throws IOException {
        URL url = new URL(strUrl);
        java.net.URLConnection connection = url.openConnection();
        connection.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                        + "(KHTML, like Gecko) Chrome/124.0 Safari/537.36");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30000);

        try (ReadableByteChannel byteChannel = Channels.newChannel(connection.getInputStream());
             FileOutputStream stream = new FileOutputStream(strFile)) {
            stream.getChannel().transferFrom(byteChannel, 0, Long.MAX_VALUE);
        }
    }

    private static String generateFileName(String url, int index) {
        // Пытаемся извлечь оригинальное имя файла из URL
        if (url.contains("/")) {
            String lastPart = url.substring(url.lastIndexOf("/") + 1);
            if (lastPart.contains(".") && lastPart.length() < 100) {
                // Проверяем, что это похоже на имя файла
                if (lastPart.matches(".*\\.[a-zA-Z0-9]{2,5}$")) {
                    return sanitizeFileName(lastPart);
                }
            }
        }

        // Если не удалось извлечь имя, генерируем своё на основе типа файла
        String extension = getFileExtension(url);
        return "file_" + (index + 1) + extension;
    }

    private static String getFileExtension(String url) {
        if (url.contains(".mp3") || url.contains(".wav") || url.contains(".m4a")) {
            return ".mp3";
        } else if (url.contains(".jpg") || url.contains(".jpeg")) {
            return ".jpg";
        } else if (url.contains(".png")) {
            return ".png";
        } else if (url.contains(".gif")) {
            return ".gif";
        } else if (url.contains(".bmp")) {
            return ".bmp";
        } else {
            return ".dat";
        }
    }

    private static String sanitizeFileName(String fileName) {
        // Заменяем недопустимые символы в имени файла
        return fileName.replaceAll("[^a-zA-Z0-9.-]", "_");
    }

    private static boolean isValidUrl(String url) {
        return url != null &&
                (url.startsWith("http://") || url.startsWith("https://")) &&
                url.length() > 10;
    }
}