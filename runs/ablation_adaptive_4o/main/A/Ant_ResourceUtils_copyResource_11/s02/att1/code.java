public static void copyResource(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified, boolean append, String inputEncoding,
                                String outputEncoding, Project project, boolean force) throws IOException {

    if (!shouldCopy(overwrite, source, dest)) {
        return;
    }

    File destFile = getDestinationFile(dest);
    handleReadOnlyDestination(destFile, force);

    if (hasFilters(filters)) {
        copyWithFilters(source, dest, filters, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (requiresEncodingOrFilterChains(filterChains, inputEncoding, outputEncoding)) {
        copyWithEncodingOrFilterChains(source, dest, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (isFileToFileCopy(source, destFile)) {
        copyFileToFile(source, destFile);
    } else {
        copyStreamToStream(source, dest, append, project);
    }

    if (preserveLastModified) {
        preserveLastModified(dest, source);
    }
}

private static boolean shouldCopy(boolean overwrite, Resource source, Resource dest) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestinationFile(Resource dest) {
    FileProvider fileProvider = dest.as(FileProvider.class);
    return fileProvider != null ? fileProvider.getFile() : null;
}

private static void handleReadOnlyDestination(File destFile, boolean force) throws IOException {
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("Can't write to read-only destination file " + destFile);
        } else if (!FileUtils.getFileUtils().tryHardToDelete(destFile)) {
            throw new IOException("Failed to delete read-only destination file " + destFile);
        }
    }
}

private static boolean hasFilters(FilterSetCollection filters) {
    return filters != null && filters.hasFilters();
}

private static boolean requiresEncodingOrFilterChains(Vector filterChains, String inputEncoding, String outputEncoding) {
    return (filterChains != null && !filterChains.isEmpty()) ||
           (inputEncoding != null && !inputEncoding.equals(outputEncoding)) ||
           (inputEncoding == null && outputEncoding != null);
}

private static boolean isFileToFileCopy(Resource source, File destFile) {
    return source.as(FileProvider.class) != null && destFile != null;
}

private static void copyWithFilters(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains,
                                    boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    try (BufferedReader in = createBufferedReader(source, inputEncoding);
         BufferedWriter out = createBufferedWriter(dest, append, outputEncoding, project)) {

        BufferedReader filteredReader = applyFilterChains(in, filterChains, project);
        LineTokenizer lineTokenizer = new LineTokenizer();
        lineTokenizer.setIncludeDelims(true);

        String line;
        while ((line = lineTokenizer.getToken(filteredReader)) != null) {
            out.write(line.isEmpty() ? System.lineSeparator() : filters.replaceTokens(line));
        }
    }
}

private static void copyWithEncodingOrFilterChains(Resource source, Resource dest, Vector filterChains, boolean append,
                                                   String inputEncoding, String outputEncoding, Project project) throws IOException {
    try (BufferedReader in = createBufferedReader(source, inputEncoding);
         BufferedWriter out = createBufferedWriter(dest, append, outputEncoding, project)) {

        BufferedReader filteredReader = applyFilterChains(in, filterChains, project);
        char[] buffer = new char[FileUtils.BUF_SIZE];
        int nRead;
        while ((nRead = filteredReader.read(buffer)) != -1) {
            out.write(buffer, 0, nRead);
        }
    }
}

private static void copyFileToFile(Resource source, File destFile) throws IOException {
    File sourceFile = ((FileProvider) source.as(FileProvider.class)).getFile();
    ensureParentDirectoryExists(destFile);

    try (FileInputStream in = new FileInputStream(sourceFile);
         FileOutputStream out = new FileOutputStream(destFile);
         FileChannel srcChannel = in.getChannel();
         FileChannel destChannel = out.getChannel()) {

        long position = 0;
        long count = srcChannel.size();
        while (position < count) {
            long chunk = Math.min(FileUtils.MAX_IO_CHUNK_SIZE, count - position);
            position += destChannel.transferFrom(srcChannel, position, chunk);
        }
    }
}

private static void copyStreamToStream(Resource source, Resource dest, boolean append, Project project) throws IOException {
    try (InputStream in = source.getInputStream();
         OutputStream out = getOutputStream(dest, append, project)) {

        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count;
        while ((count = in.read(buffer)) != -1) {
            out.write(buffer, 0, count);
        }
    }
}

private static void preserveLastModified(Resource dest, Resource source) {
    Touchable t = dest.as(Touchable.class);
    if (t != null) {
        t.touch(source.getLastModified());
    }
}

private static BufferedReader createBufferedReader(Resource source, String inputEncoding) throws IOException {
    InputStreamReader isr = inputEncoding == null
            ? new InputStreamReader(source.getInputStream())
            : new InputStreamReader(source.getInputStream(), inputEncoding);
    return new BufferedReader(isr);
}

private static BufferedWriter createBufferedWriter(Resource dest, boolean append, String outputEncoding, Project project) throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw = outputEncoding == null
            ? new OutputStreamWriter(os)
            : new OutputStreamWriter(os, outputEncoding);
    return new BufferedWriter(osw);
}

private static BufferedReader applyFilterChains(BufferedReader in, Vector filterChains, Project project) {
    if (filterChains == null || filterChains.isEmpty()) {
        return in;
    }
    ChainReaderHelper crh = new ChainReaderHelper();
    crh.setBufferSize(FileUtils.BUF_SIZE);
    crh.setPrimaryReader(in);
    crh.setFilterChains(filterChains);
    crh.setProject(project);
    return new BufferedReader(crh.getAssembledReader());
}

private static void ensureParentDirectoryExists(File destFile) throws IOException {
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new IOException("Failed to create the parent directory for " + destFile);
    }
}