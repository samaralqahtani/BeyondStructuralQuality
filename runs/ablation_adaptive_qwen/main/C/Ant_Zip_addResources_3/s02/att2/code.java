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
        addParentDirs(null, prefix, zOut, "", getDefaultDirMode(zfs));
    }

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createProcessingContext(zfs, fileset, zf);
        
        for (int i = 0; i < resources.length; i++) {
            processResource(resources[i], zOut, context, prefix, fullpath);
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet zfs) {
    if (zfs != null) {
        return zfs.getPrefix(getProject());
    }
    return "";
}

private String getFullpath(ArchiveFileSet zfs) {
    if (zfs != null) {
        return zfs.getFullpath(getProject());
    }
    return "";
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

private int getDefaultDirMode(ArchiveFileSet zfs) {
    return zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private ResourceProcessingContext createProcessingContext(ArchiveFileSet zfs, 
                                                          FileSet fileset, 
                                                          ZipFile zf) throws IOException {
    ResourceProcessingContext context = new ResourceProcessingContext();
    
    if (zfs == null || zfs.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
        context.base = fileset.getDir(getProject());
    } else if (zfs instanceof ZipFileSet) {
        zf = new ZipFile(zfs.getSrc(getProject()), encoding);
        context.zf = zf;
    }
    
    context.dirMode = zfs != null ? zfs.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
    context.fileMode = zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
    context.zfs = zfs;
    
    return context;
}

private void processResource(Resource resource, ZipOutputStream zOut, 
                             ResourceProcessingContext context,
                             String prefix, String fullpath) throws IOException {
    String name = getResourceName(resource, fullpath);
    
    if ("".equals(name)) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, zOut, context, name, prefix);
    } else {
        processFileResource(resource, zOut, context, name, prefix);
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, ZipOutputStream zOut,
                                     ResourceProcessingContext context,
                                     String name, String prefix) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = getDirectoryMode(context, resource);
    addDirectoryResource(resource, name, prefix, context.base, zOut,
                         context.dirMode, thisDirMode);
}

private int getDirectoryMode(ResourceProcessingContext context, Resource resource) 
        throws IOException {
    if (context.zfs != null && context.zfs.hasDirModeBeenSet()) {
        return context.dirMode;
    }
    return getUnixMode(resource, context.zf, context.dirMode);
}

private void processFileResource(Resource resource, ZipOutputStream zOut,
                                ResourceProcessingContext context,
                                String name, String prefix) throws IOException {
    addParentDirs(context.base, name, zOut, prefix, context.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, prefix + name, context.fileMode);
    } else {
        int thisFileMode = getFileMode(context, resource);
        addResource(resource, name, prefix, zOut, thisFileMode, 
                    context.zf, getSourceFile(context));
    }
}

private int getFileMode(ResourceProcessingContext context, Resource resource) 
        throws IOException {
    if (context.zfs != null && context.zfs.hasFileModeBeenSet()) {
        return context.fileMode;
    }
    return getUnixMode(resource, context.zf, context.fileMode);
}

private File getSourceFile(ResourceProcessingContext context) {
    return context.zfs == null ? null : context.zfs.getSrc(getProject());
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    ArchiveFileSet zfs = null;
}