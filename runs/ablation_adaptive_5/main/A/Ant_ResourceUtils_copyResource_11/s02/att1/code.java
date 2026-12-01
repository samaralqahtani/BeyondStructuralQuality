public static void copyResource(Resource source, Resource dest,
                                FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified,
                                boolean append, String inputEncoding,
                                String outputEncoding, Project project,
                                boolean force) throws IOException {
    if (!shouldCopy(source, dest, overwrite)) {
        return;
    }

    boolean hasFilters = filters != null && filters.hasFilters();
    boolean hasFilterChains = filterChains != null && !filterChains.isEmpty();
    File sourceFile = getFile(source);
    File destFile = getFile(dest);

    prepareDestination(destFile, force);

    if (hasFilters || hasFilterChains
            || encodingsDiffer(inputEncoding, outputEncoding)) {
        copyText(source, dest, filters, filterChains, hasFilters,
                 hasFilterChains, append, inputEncoding, outputEncoding,
                 project);
    } else if (sourceFile != null && destFile != null) {
        copyFile(sourceFile, destFile);
    } else {
        copyBinary(source, dest, append, project);
    }

    preserveLastModified(source, dest, preserveLastModified);
}

private static boolean shouldCopy(Resource source, Resource dest,
                                  boolean overwrite) {
    return overwrite || SelectorUtils.isOutOfDate(
        source,
        dest,
        FileUtils.getFileUtils().getFileTimestampGranularity()
    );
}

private static File getFile(Resource resource) {
    FileProvider provider = resource.as(FileProvider.class);
    return provider == null ? null : provider.getFile();
}

private static void prepareDestination(File destFile, boolean force)
        throws IOException {
    if (destFile == null || !destFile.isFile() || destFile.canWrite()) {
        return;
    }

    if (!force) {
        throw new IOException(
            "can't write to read-only destination file " + destFile
        );
    }

    if (!FILE_UTILS.tryHardToDelete(destFile)) {
        throw new IOException(
            "failed to delete read-only destination file " + destFile
        );
    }
}

private static boolean encodingsDiffer(String inputEncoding,
                                       String outputEncoding) {
    return inputEncoding == null
        ? outputEncoding != null
        : !inputEncoding.equals(outputEncoding);
}

private static void copyText(Resource source, Resource dest,
                             FilterSetCollection filters, Vector filterChains,
                             boolean hasFilters, boolean hasFilterChains,
                             boolean append, String inputEncoding,
                             String outputEncoding, Project project)
        throws IOException {
    try (InputStream input = source.getInputStream();
         Reader decoded = createReader(input, inputEncoding);
         BufferedReader primary = new BufferedReader(decoded);
         BufferedReader in = applyFilterChains(
             primary, filterChains, hasFilterChains, project
         );
         OutputStream output = getOutputStream(dest, append, project);
         Writer encoded = createWriter(output, outputEncoding);
         BufferedWriter out = new BufferedWriter(encoded)) {

        if (hasFilters) {
            copyFilteredLines(in, out, filters);
        } else {
            copyCharacters(in, out);
        }
    }
}

private static Reader createReader(InputStream input, String encoding)
        throws IOException {
    return encoding == null
        ? new InputStreamReader(input)
        : new InputStreamReader(input, encoding);
}

private static Writer createWriter(OutputStream output, String encoding)
        throws IOException {
    return encoding == null
        ? new OutputStreamWriter(output)
        : new OutputStreamWriter(output, encoding);
}

private static BufferedReader applyFilterChains(
        BufferedReader primary, Vector filterChains,
        boolean hasFilterChains, Project project) throws IOException {
    if (!hasFilterChains) {
        return primary;
    }

    ChainReaderHelper helper = new ChainReaderHelper();
    helper.setBufferSize(FileUtils.BUF_SIZE);
    helper.setPrimaryReader(primary);
    helper.setFilterChains(filterChains);
    helper.setProject(project);
    return new BufferedReader(helper.getAssembledReader());
}

private static void copyFilteredLines(BufferedReader in, BufferedWriter out,
                                      FilterSetCollection filters)
        throws IOException {
    LineTokenizer tokenizer = new LineTokenizer();
    tokenizer.setIncludeDelims(true);

    String line;
    while ((line = tokenizer.getToken(in)) != null) {
        if (line.length() == 0) {
            out.newLine();
        } else {
            out.write(filters.replaceTokens(line));
        }
    }
}

private static void copyCharacters(Reader in, Writer out) throws IOException {
    char[] buffer = new char[FileUtils.BUF_SIZE];
    int count;

    while ((count = in.read(buffer)) != -1) {
        out.write(buffer, 0, count);
    }
}

private static void copyFile(File sourceFile, File destFile)
        throws IOException {
    createParentDirectory(destFile);

    try (FileInputStream input = new FileInputStream(sourceFile);
         FileOutputStream output = new FileOutputStream(destFile);
         FileChannel sourceChannel = input.getChannel();
         FileChannel destChannel = output.getChannel()) {

        long position = 0;
        long size = sourceChannel.size();

        while (position < size) {
            long chunkSize = Math.min(MAX_IO_CHUNK_SIZE, size - position);
            long transferred =
                destChannel.transferFrom(sourceChannel, position, chunkSize);

            if (transferred <= 0) {
                throw new IOException(
                    "failed to copy data from " + sourceFile
                    + " to " + destFile
                );
            }
            position += transferred;
        }
    }
}

private static void createParentDirectory(File destFile) throws IOException {
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new IOException(
            "failed to create the parent directory for " + destFile
        );
    }
}

private static void copyBinary(Resource source, Resource dest,
                               boolean append, Project project)
        throws IOException {
    try (InputStream in = source.getInputStream();
         OutputStream out = getOutputStream(dest, append, project)) {
        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count;

        while ((count = in.read(buffer)) != -1) {
            out.write(buffer, 0, count);
        }
    }
}

private static void preserveLastModified(Resource source, Resource dest,
                                         boolean preserve) {
    if (!preserve) {
        return;
    }

    Touchable touchable = dest.as(Touchable.class);
    if (touchable != null) {
        setLastModified(touchable, source.getLastModified());
    }
}