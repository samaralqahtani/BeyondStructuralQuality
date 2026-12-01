protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException {

    ArchiveFileSet archiveFileSet = getArchiveFileSet(fileset);
    String prefix = getPrefix(archiveFileSet);
    String fullpath = getFullpath(archiveFileSet);
    int dirMode = getDirectoryMode(archiveFileSet);
    int fileMode = getFileMode(archiveFileSet);

    validateFileSetPath(prefix, fullpath, resources.length);
    prefix = preparePrefix(prefix, zOut, dirMode);

    File source = archiveFileSet == null
        ? null : archiveFileSet.getSrc(getProject());
    boolean dealingWithFiles = source == null;
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    ZipFile zip = null;

    try {
        if (source != null && archiveFileSet instanceof ZipFileSet) {
            zip = new ZipFile(source, encoding);
        }

        for (int i = 0; i < resources.length; i++) {
            addFileSetResource(resources[i], fullpath, prefix, base,
                               source, archiveFileSet, zip, zOut,
                               dealingWithFiles, dirMode, fileMode);
        }
    } finally {
        if (zip != null) {
            zip.close();
        }
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet
        ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet fileset) {
    return fileset == null ? "" : fileset.getPrefix(getProject());
}

private String getFullpath(ArchiveFileSet fileset) {
    return fileset == null ? "" : fileset.getFullpath(getProject());
}

private int getDirectoryMode(ArchiveFileSet fileset) {
    return fileset == null
        ? ArchiveFileSet.DEFAULT_DIR_MODE
        : fileset.getDirMode(getProject());
}

private int getFileMode(ArchiveFileSet fileset) {
    return fileset == null
        ? ArchiveFileSet.DEFAULT_FILE_MODE
        : fileset.getFileMode(getProject());
}

private void validateFileSetPath(String prefix, String fullpath,
                                 int resourceCount) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }

    if (resourceCount != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private String preparePrefix(String prefix, ZipOutputStream zOut, int dirMode)
    throws IOException {

    if (prefix.length() == 0) {
        return prefix;
    }

    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    addParentDirs(null, prefix, zOut, "", dirMode);
    return prefix;
}

private void addFileSetResource(Resource resource, String fullpath,
                                String prefix, File base, File source,
                                ArchiveFileSet archiveFileSet, ZipFile zip,
                                ZipOutputStream zOut, boolean dealingWithFiles,
                                int dirMode, int fileMode)
    throws IOException {

    String name = getResourceName(resource, fullpath);
    if (name.length() == 0) {
        return;
    }

    if (resource.isDirectory()) {
        addFileSetDirectory(resource, name, prefix, base, archiveFileSet,
                            zip, zOut, dirMode);
    } else {
        addFileSetFile(resource, name, prefix, base, source, archiveFileSet,
                       zip, zOut, dealingWithFiles, dirMode, fileMode);
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void addFileSetDirectory(Resource resource, String name,
                                 String prefix, File base,
                                 ArchiveFileSet archiveFileSet, ZipFile zip,
                                 ZipOutputStream zOut, int dirMode)
    throws IOException {

    if (doFilesonly) {
        return;
    }

    int resourceMode = archiveFileSet != null
        && archiveFileSet.hasDirModeBeenSet()
        ? dirMode : getUnixMode(resource, zip, dirMode);

    addDirectoryResource(resource, name, prefix, base, zOut,
                         dirMode, resourceMode);
}

private void addFileSetFile(Resource resource, String name, String prefix,
                            File base, File source,
                            ArchiveFileSet archiveFileSet, ZipFile zip,
                            ZipOutputStream zOut, boolean dealingWithFiles,
                            int dirMode, int fileMode)
    throws IOException {

    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
        return;
    }

    int resourceMode = archiveFileSet != null
        && archiveFileSet.hasFileModeBeenSet()
        ? fileMode : getUnixMode(resource, zip, fileMode);

    addResource(resource, name, prefix, zOut, resourceMode, zip, source);
}