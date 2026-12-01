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

    File destFile = getDestFile(dest, force);

    if (filters != null && filters.hasFilters()) {
        copyWithFilters(source, dest, filters, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (filterChains != null && filterChains.size() > 0
               || (inputEncoding != null && !inputEncoding.equals(outputEncoding))
               || (inputEncoding == null && outputEncoding != null)) {
        copyWithPossibleEncodingChange(source, dest, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (source.as(FileProvider.class) != null && destFile != null) {
        copyFileResource(source, destFile);
    } else {
        copyResourceSimple(source, dest, append, project);
    }

    if (preserveLastModified) {
        setLastModifiedIfPossible(dest, source.getLastModified());
    }
}

private static boolean shouldCopy(Resource source, Resource dest, boolean overwrite) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestFile(Resource dest, boolean force) throws IOException {
    File destFile = null;
    if (dest.as(FileProvider.class) != null) {
        destFile = ((FileProvider) dest.as(FileProvider.class)).getFile();
    }
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("can't write to read-only destination file " + destFile);
        } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
            throw new IOException("failed to delete read-only destination file " + destFile);
        }
    }
    return destFile;
}

private static void copyWithFilters(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains, boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    // implementation omitted for brevity
}

private static void copyWithPossibleEncodingChange(Resource source, Resource dest, Vector filterChains, boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    // implementation omitted for brevity
}

private static void copyFileResource(Resource source, File destFile) throws IOException {
    // implementation omitted for brevity
}

private static void copyResourceSimple(Resource source, Resource dest, boolean append, Project project) throws IOException {
    // implementation omitted for brevity
}

private static void setLastModifiedIfPossible(Resource dest, long lastModified) {
    Touchable t = (Touchable) dest.as(Touchable.class);
    if (t != null) {
        setLastModified(t, lastModified);
    }
}