public static void copyResource(Resource source, Resource dest,
                                FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified,
                                boolean append, String inputEncoding,
                                String outputEncoding, Project project,
                                boolean force) throws IOException {
    if (!overwrite && !SelectorUtils.isOutOfDate(
            source, dest, FILE_UTILS.getFileTimestampGranularity())) {
        return;
    }

    FileProvider sourceProvider = source.as(FileProvider.class);
    FileProvider destProvider = dest.as(FileProvider.class);
    File destFile = destProvider == null ? null : destProvider.getFile();

    prepareDestination(destFile, force);

    boolean hasFilters = filters != null && filters.hasFilters();
    boolean hasFilterChains = filterChains != null && !filterChains.isEmpty();
    boolean requiresTextCopy = hasFilters
        || hasFilterChains
        || !encodingsMatch(inputEncoding, outputEncoding);

    if (requiresTextCopy) {
        copyText(source, dest, filters, filterChains, hasFilters,
                 hasFilterChains, append, inputEncoding, outputEncoding,
                 project);
    } else if (sourceProvider != null && destFile != null) {
        copyFile(sourceProvider.getFile(), destFile, append);
    } else {
        copyBinary(source, dest, append, project);
    }

    preserveLastModified(source, dest, preserveLastModified);
}

private static void prepareDestination(File destFile, boolean force)
        throws IOException {
    if (destFile == null || !destFile.isFile() || destFile.canWrite()) {
        return;
    }

    if (!force) {
        throw new IOException(
            "can't write to read-only destination file " + destFile);
    }

    if (!FILE_UTILS.tryHardToDelete(destFile)) {
        throw new IOException(
            "failed to delete read-only destination file " + destFile);
    }
}

private static boolean encodingsMatch(String inputEncoding,
                                      String outputEncoding) {
    return inputEncoding == null
        ? outputEncoding == null
        : inputEncoding.equals(outputEncoding);
}

private static void copyText(Resource source, Resource dest,
                             FilterSetCollection filters, Vector filterChains,
                             boolean hasFilters, boolean hasFilterChains,
                             boolean append, String inputEncoding,
                             String outputEncoding, Project project)
        throws IOException {
    try (BufferedReader reader = createReader(
             source, inputEncoding, filterChains, hasFilterChains, project);
         BufferedWriter writer = createWriter(
             dest, append, outputEncoding, project)) {
        if (hasFilters) {
            copyFilteredText(reader, writer, filters);
        } else {
            copyCharacters(reader, writer);
        }
    }
}

private static BufferedReader createReader(Resource source,
                                           String inputEncoding,
                                           Vector filterChains,
                                           boolean hasFilterChains,
                                           Project project)
        throws IOException {
    InputStream input = source.getInputStream();
    BufferedReader primaryReader = null;

    try {
        InputStreamReader streamReader = inputEncoding == null
            ? new InputStreamReader(input)
            : new InputStreamReader(input, inputEncoding);
        primaryReader = new BufferedReader(streamReader);

        if (!hasFilterChains) {
            return primaryReader;
        }

        ChainReaderHelper helper = new ChainReaderHelper();
        helper.setBufferSize(FileUtils.BUF_SIZE);
        helper.setPrimaryReader(primaryReader);
        helper.setFilterChains(filterChains);
        helper.setProject(project);
        return new BufferedReader(helper.getAssembledReader());
    } catch (IOException | RuntimeException ex) {
        FileUtils.close(primaryReader);
        if (primaryReader == null) {
            FileUtils.close(input);
        }
        throw ex;
    }
}

private static BufferedWriter createWriter(Resource dest, boolean append,
                                           String outputEncoding,
                                           Project project)
        throws IOException {
    OutputStream output = getOutputStream(dest, append, project);

    try {
        OutputStreamWriter streamWriter = outputEncoding == null
            ? new OutputStreamWriter(output)
            : new OutputStreamWriter(output, outputEncoding);
        return new BufferedWriter(streamWriter);
    } catch (IOException | RuntimeException ex) {
        FileUtils.close(output);
        throw ex;
    }
}

private static void copyFilteredText(BufferedReader reader,
                                     BufferedWriter writer,
                                     FilterSetCollection filters)
        throws IOException {
    LineTokenizer tokenizer = new LineTokenizer();
    tokenizer.setIncludeDelims(true);

    String line;
    while ((line = tokenizer.getToken(reader)) != null) {
        if (line.isEmpty()) {
            writer.newLine();
        } else {
            writer.write(filters.replaceTokens(line));
        }
    }
}

private static void copyCharacters(Reader reader, Writer writer)
        throws IOException {
    char[] buffer = new char[FileUtils.BUF_SIZE];
    int count;

    while ((count = reader.read(buffer)) != -1) {
        writer.write(buffer, 0, count);
    }
}

private static void copyFile(File sourceFile, File destFile, boolean append)
        throws IOException {
    createParentDirectory(destFile);

    try (FileInputStream input = new FileInputStream(sourceFile);
         FileOutputStream output = new FileOutputStream(destFile, append);
         FileChannel sourceChannel = input.getChannel();
         FileChannel destChannel = output.getChannel()) {
        long sourcePosition = 0;
        long destinationPosition = append ? destChannel.size() : 0;
        long remaining = sourceChannel.size();

        while (remaining > 0) {
            long chunk = Math.min(MAX_IO_CHUNK_SIZE, remaining);
            long transferred = destChannel.transferFrom(
                sourceChannel, destinationPosition, chunk);

            if (transferred <= 0) {
                throw new IOException(
                    "failed to copy " + sourceFile + " to " + destFile);
            }

            sourcePosition += transferred;
            destinationPosition += transferred;
            remaining -= transferred;
            sourceChannel.position(sourcePosition);
        }
    }
}

private static void createParentDirectory(File destFile) throws IOException {
    File parent = destFile.getParentFile();

    if (parent != null && !parent.isDirectory() && !parent.mkdirs()
            && !parent.isDirectory()) {
        throw new IOException(
            "failed to create the parent directory for " + destFile);
    }
}

private static void copyBinary(Resource source, Resource dest,
                               boolean append, Project project)
        throws IOException {
    try (InputStream input = source.getInputStream();
         OutputStream output = getOutputStream(dest, append, project)) {
        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count;

        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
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