public static void copyResource(Resource source, Resource dest,
                                FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified,
                                boolean append,
                                String inputEncoding, String outputEncoding,
                                Project project, boolean force)
        throws IOException {
    if (!shouldCopy(source, dest, overwrite)) {
        return;
    }

    File destFile = getDestFile(dest);
    checkDestFile(destFile, force);

    if (filters != null && filters.hasFilters()) {
        copyWithFilterSets(source, dest, filters, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (filterChains != null && filterChains.size() > 0
            || !Objects.equals(inputEncoding, outputEncoding)) {
        copyWithFilterChainsOrDifferentEncoding(source, dest, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (source.as(FileProvider.class) != null && destFile != null) {
        copyFileToFile(source, destFile);
    } else {
        copyStreamToStream(source, dest, append, project);
    }

    if (preserveLastModified) {
        setLastModifiedIfPossible(dest, source.getLastModified());
    }
}

private static boolean shouldCopy(Resource source, Resource dest, boolean overwrite) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestFile(Resource dest) {
    FileProvider fileProvider = dest.as(FileProvider.class);
    return fileProvider != null ? fileProvider.getFile() : null;
}

private static void checkDestFile(File destFile, boolean force) throws IOException {
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("can't write to read-only destination file " + destFile);
        } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
            throw new IOException("failed to delete read-only destination file " + destFile);
        }
    }
}

private static void copyWithFilterSets(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains, boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    // implementation of copy with filter sets
}

private static void copyWithFilterChainsOrDifferentEncoding(Resource source, Resource dest, Vector filterChains, boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    // implementation of copy with filter chains or different encoding
}

private static void copyFileToFile(Resource source, File destFile) throws IOException {
    // implementation of copy file to file
}

private static void copyStreamToStream(Resource source, Resource dest, boolean append, Project project) throws IOException {
    // implementation of copy stream to stream
}

private static void setLastModifiedIfPossible(Resource dest, long lastModified) {
    Touchable touchable = dest.as(Touchable.class);
    if (touchable != null) {
        setLastModified(touchable, lastModified);
    }
}