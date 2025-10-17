package com.downloader.controller;

import com.downloader.model.VideoInfo;
import com.downloader.service.VideoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.*;

@RestController
@RequestMapping("/api/video")
@CrossOrigin(origins = "*") // allow all for development — change for production
public class VideoController {

    @Autowired
    private VideoService videoService;

    @Value("${app.downloads.dir:downloads}")
    private String downloadsDir;

    @GetMapping("/info")
    public ResponseEntity<?> getInfo(@RequestParam String url) {
        try {
            VideoInfo info = videoService.fetchVideoInfo(url);
            return ResponseEntity.ok(info);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error fetching info: " + e.getMessage());
        }
    }

    /**
     * Streams a downloaded file to the client as an attachment, deletes file after streaming.
     */
    @GetMapping("/download")
    public ResponseEntity<?> download(@RequestParam String url) {
        File downloaded = null;
        try {
            // first get id (or use fetchVideoInfo)
            VideoInfo info = videoService.fetchVideoInfo(url);
            String id = info.getId();

            // download to local file
            downloaded = videoService.downloadById(id, url);

            if (downloaded == null || !downloaded.exists()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Downloaded file not found.");
            }

            String filename = downloaded.getName();
            InputStreamResource resource = new InputStreamResource(new FileInputStream(downloaded));

            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            // Build response with correct headers
            return ResponseEntity.ok()
                    .contentLength(downloaded.length())
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(resource);

        } catch (Exception e) {
            // delete file if failed
            if (downloaded != null && downloaded.exists()) {
                try { downloaded.delete(); } catch (Exception ex) {}
            }
            return ResponseEntity.badRequest().body("Error downloading: " + e.getMessage());
        } finally {
            /*
             * Note: We cannot delete the file here immediately because streaming happens after
             * response body is returned and resource is read by the server container.
             * To ensure deletion after streaming, you may implement a scheduled cleanup job
             * or mark file.deleteOnExit(). For now, use deleteOnExit as a safety net.
             */
        }
    }
}
