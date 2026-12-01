protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException {

    ArchiveFileSet archiveFileSet = getArchiveFileSet(fileset);
    String prefix = getPrefix(archiveFileSet);
    String fullpath = getFullpath(archiveFileSet);
    int dirMode = getDirectoryMode(archiveFileSet);
    int fileMode = getFileMode(archiveFileSet);

    validateFileSetAttributes(prefix, fullpath, resources.length);

    prefix = normalizePrefix(prefix);
    if (prefix.length() > 0) {
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    File source = archiveFileSet == null
        ? null : archiveFileSet.getSrc(getProject());
    boolean dealingWithFiles = source == null;
    File base = dealingWithFiles ? fileset.getDir(getProject()) : null;
    ZipFile zipFile = null;

    try {
        if (!dealingWithFiles && archiveFileSet instanceof ZipFileSet) {
            zipFile = new ZipFile(source, encoding);
        }

        for (int i = 0; i < resources.length; i++) {
            addFileSetResource(resources[i], fullpath, prefix, base, source,
                               archiveFileSet, zipFile, dealingWithFiles,
                               dirMode, fileMode, zOut);
        }
    } finally {
        if (zipFile != null) {
            zipFile.close();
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

private void validateFileSetAttributes(String prefix, String fullpath,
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

private String normalizePrefix(String prefix) {
    if (prefix.length() > 0
        && !prefix.endsWith("/")
        && !prefix.endsWith("\\")) {
        return prefix + "/";
    }
    return prefix;
}

private void addFileSetResource(Resource resource, String fullpath,
                                String prefix, File base, File source,
                                ArchiveFileSet archiveFileSet,
                                ZipFile zipFile, boolean dealingWithFiles,
                                int dirMode, int fileMode,
                                ZipOutputStream zOut)
    throws IOException {

    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    name = name.replace(File.separatorChar, '/');

    if ("".equals(name)) {
        return;
    }

    if (resource.isDirectory()) {
        addFileSetDirectory(resource, name, prefix, base, archiveFileSet,
                            zipFile, dirMode, zOut);
    } else {
        addFileSetFile(resource, name, prefix, base, source, archiveFileSet,
                       zipFile, dealingWithFiles, dirMode, fileMode, zOut);
    }
}

private void addFileSetDirectory(Resource resource, String name,
                                 String prefix, File base,
                                 ArchiveFileSet archiveFileSet,
                                 ZipFile zipFile, int dirMode,
                                 ZipOutputStream zOut)
    throws IOException {

    if (doFilesonly) {
        return;
    }

    int resourceMode = archiveFileSet != null
        && archiveFileSet.hasDirModeBeenSet()
        ? dirMode : getUnixMode(resource, zipFile, dirMode);

    addDirectoryResource(resource, name, prefix, base, zOut,
                         dirMode, resourceMode);
}

private void addFileSetFile(Resource resource, String name, String prefix,
                            File base, File source,
                            ArchiveFileSet archiveFileSet, ZipFile zipFile,
                            boolean dealingWithFiles, int dirMode,
                            int fileMode, ZipOutputStream zOut)
    throws IOException {

    addParentDirs(base, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
        return;
    }

    int resourceMode = archiveFileSet != null
        && archiveFileSet.hasFileModeBeenSet()
        ? fileMode : getUnixMode(resource, zipFile, fileMode);

    addResource(resource, name, prefix, zOut, resourceMode, zipFile, source);
}