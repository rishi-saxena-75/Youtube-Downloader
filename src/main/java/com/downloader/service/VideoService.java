package com.downloader.service;

import com.downloader.model.VideoInfo;
import com.downloader.util.CommandExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class VideoService {

    @Value("${app.downloads.dir:downloads}")
    private String downloadsDir;

    // Ensure download directory exists
    private void ensureDownloadsDir() throws IOException {
        Path dir = Path.of(downloadsDir);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
    }

    /** Fetch title, thumbnail, duration, id using yt-dlp */
    public VideoInfo fetchVideoInfo(String url) throws Exception {
        // safer to ask yt-dlp for id, title, etc.
        String idCmd = String.format("yt-dlp --get-id %s", url);
        String titleCmd = String.format("yt-dlp --get-title %s", url);
        String thumbCmd = String.format("yt-dlp --get-thumbnail %s", url);
        String durCmd = String.format("yt-dlp --get-duration %s", url);

        String id = CommandExecutor.run(CommandExecutor.shellCommand(idCmd));
        String title = CommandExecutor.run(CommandExecutor.shellCommand(titleCmd));
        String thumbnail = CommandExecutor.run(CommandExecutor.shellCommand(thumbCmd));
        String duration = CommandExecutor.run(CommandExecutor.shellCommand(durCmd));

        if (id == null || id.isBlank()) {
            throw new RuntimeException("Unable to get video id from yt-dlp. Output: " + id);
        }
        return new VideoInfo(id.trim(), title != null ? title.trim() : "", thumbnail != null ? thumbnail.trim() : "", duration != null ? duration.trim() : "");
    }

    /**
     * Download video using yt-dlp to downloads/{id}.{ext}
     * Returns the downloaded File object.
     */
    public File downloadById(String id, String url) throws Exception {
        ensureDownloadsDir();

        // Output template: downloads/{id}.%(ext)s
        String outputTemplate = downloadsDir + File.separator + id + ".%(ext)s";

        // Build full command
        String downloadCmd = String.format("yt-dlp -f best -o \"%s\" %s", outputTemplate, url);

        // run
        String out = CommandExecutor.run(CommandExecutor.shellCommand(downloadCmd));
        // after running, we have to find the produced file (id.*)
        File dir = new File(downloadsDir);
        File[] matches = dir.listFiles(new FilenameFilter() {
            @Override
            public boolean accept(File dir1, String name) {
                return name.startsWith(id + ".");
            }
        });

        if (matches == null || matches.length == 0) {
            // include output in error for debugging
            throw new RuntimeException("Download failed or file not found. yt-dlp output:\n" + out);
        }

        // Return the first match (yt-dlp creates single file)
        return matches[0];
    }
}
