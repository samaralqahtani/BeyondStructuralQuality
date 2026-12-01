protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);
    
    validatePrefixAndFullpath(prefix, fullpath);
    validateFullpathForResourceCount(fullpath, resources);
    
    if (prefix.length() > 0) {
        prefix = normalizePrefix(prefix);
        addParentDirs(null, prefix, zOut, "", getDirMode(zfs));
    }

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createProcessingContext(zfs, fileset, zf);
        zf = context.zipFile;
        
        for (int i = 0; i < resources.length; i++) {
            processResource(resources[i], zOut, context, fullpath, prefix, zfs);
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getPrefix(getProject()) : "";
}

private String getFullpath(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFullpath(getProject()) : "";
}

private int getDirMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private int getFileMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private void validatePrefixAndFullpath(String prefix, String fullpath) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }
}

private void validateFullpathForResourceCount(String fullpath, Resource[] resources) {
    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private String normalizePrefix(String prefix) {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    return prefix;
}

private class ResourceProcessingContext {
    boolean dealingWithFiles;
    File base;
    ZipFile zipFile;
    int dirMode;
    int fileMode;
    ArchiveFileSet zfs;
}

private ResourceProcessingContext createProcessingContext(ArchiveFileSet zfs, 
                                                         FileSet fileset, 
                                                         ZipFile zf) throws IOException {
    ResourceProcessingContext context = new ResourceProcessingContext();
    context.zfs = zfs;
    context.dirMode = getDirMode(zfs);
    context.fileMode = getFileMode(zfs);
    
    if (zfs == null || zfs.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
        context.base = fileset.getDir(getProject());
    } else if (zfs instanceof ZipFileSet) {
        context.zipFile = new ZipFile(zfs.getSrc(getProject()), encoding);
    }
    
    return context;
}

private void processResource(Resource resource, ZipOutputStream zOut,
                           ResourceProcessingContext context,
                           String fullpath, String prefix,
                           ArchiveFileSet zfs) throws IOException {
    String name = getResourceName(resource, fullpath);
    
    if ("".equals(name)) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, zOut, context, name, prefix, zfs);
    } else {
        processFileResource(resource, zOut, context, name, prefix, zfs);
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, ZipOutputStream zOut,
                                     ResourceProcessingContext context,
                                     String name, String prefix,
                                     ArchiveFileSet zfs) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = zfs != null && zfs.hasDirModeBeenSet()
        ? context.dirMode : getUnixMode(resource, context.zipFile, context.dirMode);
    addDirectoryResource(resource, name, prefix, context.base, zOut,
                         context.dirMode, thisDirMode);
}

private void processFileResource(Resource resource, ZipOutputStream zOut,
                               ResourceProcessingContext context,
                               String name, String prefix,
                               ArchiveFileSet zfs) throws IOException {
    addParentDirs(context.base, name, zOut, prefix, context.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, prefix + name, context.fileMode);
    } else {
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet()
            ? context.fileMode : getUnixMode(resource, context.zipFile, context.fileMode);
        addResource(resource, name, prefix, zOut, thisFileMode, context.zipFile,
                    zfs == null ? null : zfs.getSrc(getProject()));
    }
}

private void closeZipFile(ZipFile zf) {
    if (zf != null) {
        try {
            zf.close();
        } catch (IOException e) {
            // Ignore exception during cleanup
        }
    }
}