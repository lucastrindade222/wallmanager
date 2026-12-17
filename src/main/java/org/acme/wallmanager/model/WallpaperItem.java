package org.acme.wallmanager.model;

import java.nio.file.Path;

public record WallpaperItem(String id, String title, Path folderPath, Path videoFilePath) {}
