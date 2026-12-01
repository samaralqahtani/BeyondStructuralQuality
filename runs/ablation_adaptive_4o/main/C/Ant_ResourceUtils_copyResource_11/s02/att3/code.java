public static void copyResource(Resource source, Resource dest,
                                FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified,
                                boolean append, String inputEncoding, String outputEncoding,
                                Project project, boolean force) throws IOException {
    if (!shouldCopy(overwrite, source, dest)) {
        return;
    }

    File destFile = getDestinationFile(dest);
    handleReadOnlyDestination(destFile, force);

    if (hasFilters(filters)) {
        copyWithFilters(source, dest, filters, filterChains, inputEncoding, outputEncoding, append, project);
    } else if (requiresEncodingOrFilterChains(filterChains, inputEncoding, outputEncoding)) {
        copyWithEncoding(source, dest, filterChains, inputEncoding, outputEncoding, append, project);
    } else if (isFileToFileCopy(source, destFile)) {
        copyFileToFile(source, destFile);
    } else {
        copyStreamToStream(source, dest, append, project);
    }

    if (preserveLastModified) {
        preserveModificationTime(source, dest);
    }
}

private static boolean shouldCopy(boolean overwrite, Resource source, Resource dest) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestinationFile(Resource dest) {
    Object fileProviderObj = dest.as(FileProvider.class);
    if (fileProviderObj instanceof FileProvider) {
        return ((FileProvider) fileProviderObj).getFile();
    }
    return null;
}

private static void handleReadOnlyDestination(File destFile, boolean force) throws IOException {
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("Can't write to read-only destination file " + destFile);
        } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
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
    Object fileProviderObj = source.as(FileProvider.class);
    return fileProviderObj instanceof FileProvider && destFile != null;
}

private static void copyWithFilters(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains,
                                     String inputEncoding, String outputEncoding, boolean append, Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding, filterChains, project);
        out = createBufferedWriter(dest, outputEncoding, append, project);

        LineTokenizer lineTokenizer = new LineTokenizer();
        lineTokenizer.setIncludeDelims(true);
        String line;
        while ((line = lineTokenizer.getToken(in)) != null) {
            out.write(line.isEmpty() ? System.lineSeparator() : filters.replaceTokens(line));
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyWithEncoding(Resource source, Resource dest, Vector filterChains, String inputEncoding,
                                     String outputEncoding, boolean append, Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding, filterChains, project);
        out = createBufferedWriter(dest, outputEncoding, append, project);

        char[] buffer = new char[FileUtils.BUF_SIZE];
        int nRead;
        while ((nRead = in.read(buffer)) != -1) {
            out.write(buffer, 0, nRead);
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyFileToFile(Resource source, File destFile) throws IOException {
    File sourceFile = ((FileProvider) source.as(FileProvider.class)).getFile();
    ensureParentDirectoryExists(destFile);

    FileInputStream in = null;
    FileOutputStream out = null;
    FileChannel srcChannel = null;
    FileChannel destChannel = null;

    try {
        in = new FileInputStream(sourceFile);
        out = new FileOutputStream(destFile);
        srcChannel = in.getChannel();
        destChannel = out.getChannel();

        long position = 0;
        long count = srcChannel.size();
        while (position < count) {
            long chunk = Math.min(MAX_IO_CHUNK_SIZE, count - position);
            position += destChannel.transferFrom(srcChannel, position, chunk);
        }
    } finally {
        FileUtils.close(destChannel);
        FileUtils.close(srcChannel);
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyStreamToStream(Resource source, Resource dest, boolean append, Project project) throws IOException {
    InputStream in = null;
    OutputStream out = null;
    try {
        in = source.getInputStream();
        out = getOutputStream(dest, append, project);

        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count;
        while ((count = in.read(buffer)) != -1) {
            out.write(buffer, 0, count);
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void preserveModificationTime(Resource source, Resource dest) {
    Object touchableObj = dest.as(Touchable.class);
    if (touchableObj instanceof Touchable) {
        setLastModified((Touchable) touchableObj, source.getLastModified());
    }
}

private static BufferedReader createBufferedReader(Resource source, String inputEncoding, Vector filterChains, Project project) throws IOException {
    InputStreamReader isr = inputEncoding == null
            ? new InputStreamReader(source.getInputStream())
            : new InputStreamReader(source.getInputStream(), inputEncoding);
    BufferedReader reader = new BufferedReader(isr);

    if (filterChains != null && !filterChains.isEmpty()) {
        ChainReaderHelper crh = new ChainReaderHelper();
        crh.setBufferSize(FileUtils.BUF_SIZE);
        crh.setPrimaryReader(reader);
        crh.setFilterChains(filterChains);
        crh.setProject(project);
        return new BufferedReader(crh.getAssembledReader());
    }

    return reader;
}

private static BufferedWriter createBufferedWriter(Resource dest, String outputEncoding, boolean append, Project project) throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw = outputEncoding == null
            ? new OutputStreamWriter(os)
            : new OutputStreamWriter(os, outputEncoding);
    return new BufferedWriter(osw);
}

private static void ensureParentDirectoryExists(File destFile) throws IOException {
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new IOException("Failed to create the parent directory for " + destFile);
    }
}