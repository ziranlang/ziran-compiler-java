package java.nio.file;

/** The types of files by the ends of their names. */
class ContentTypes {
  private static final String[] TYPES = {
    "txt", "text/plain", "text", "text/plain", "java", "text/x-java", "c", "text/x-csrc", "h", "text/x-chdr",
    "html", "text/html", "htm", "text/html", "css", "text/css", "csv", "text/csv", "md", "text/markdown",
    "js", "text/javascript", "json", "application/json", "xml", "application/xml", "pdf", "application/pdf",
    "zip", "application/zip", "jar", "application/java-archive", "gz", "application/gzip", "tar", "application/x-tar",
    "png", "image/png", "jpg", "image/jpeg", "jpeg", "image/jpeg", "gif", "image/gif", "bmp", "image/bmp",
    "webp", "image/webp", "svg", "image/svg+xml", "tif", "image/tiff", "tiff", "image/tiff", "ico", "image/vnd.microsoft.icon",
    "wav", "audio/x-wav", "mp3", "audio/mpeg", "ogg", "audio/ogg", "flac", "audio/flac", "mid", "audio/midi",
    "mp4", "video/mp4", "webm", "video/webm", "mpeg", "video/mpeg", "mpg", "video/mpeg", "avi", "video/x-msvideo",
    "ttf", "font/ttf", "otf", "font/otf", "woff", "font/woff", "woff2", "font/woff2", "sh", "application/x-sh",
    "rtf", "application/rtf", "ps", "application/postscript", "sql", "application/sql", "wasm", "application/wasm"
  };

  static String of(String end) {
    for (int i = 0; i < TYPES.length; i += 2) if (TYPES[i].equals(end)) return TYPES[i + 1];
    return null;
  }
}
