protected void tarResource(Resource resource, TarOutputStream output,
                           String virtualPath, TarFileSet tarFileSet)
    throws IOException {

    if (!resource.isExists()) {
        return;
    }

    boolean preserveLeadingSlashes = tarFileSet != null
        && tarFileSet.getPreserveLeadingSlashes();

    virtualPath = resolveVirtualPath(virtualPath, tarFileSet,
                                     preserveLeadingSlashes);
    if (virtualPath == null) {
        return;
    }

    boolean directory = resource.isDirectory();
    if (directory && !virtualPath.endsWith("/")) {
        virtualPath = virtualPath + "/";
    }

    if (!validatePathLength(virtualPath)) {
        return;
    }

    TarEntry entry = createTarEntry(resource, virtualPath,
                                    preserveLeadingSlashes);
    configureEntry(entry, resource, tarFileSet, directory);
    writeEntry(resource, output, entry, directory);
}

private String resolveVirtualPath(String virtualPath, TarFileSet tarFileSet,
                                  boolean preserveLeadingSlashes) {
    if (tarFileSet == null) {
        return virtualPath;
    }

    String fullPath = tarFileSet.getFullpath(getProject());
    if (fullPath.length() > 0) {
        virtualPath = fullPath;
    } else {
        if (virtualPath.length() == 0) {
            return null;
        }

        String prefix = tarFileSet.getPrefix(getProject());
        if (prefix.length() > 0 && !prefix.endsWith("/")) {
            prefix = prefix + "/";
        }
        virtualPath = prefix + virtualPath;
    }

    if (virtualPath.startsWith("/") && !preserveLeadingSlashes) {
        if (virtualPath.length() == 1) {
            return null;
        }
        virtualPath = virtualPath.substring(1);
    }

    return virtualPath;
}

private boolean validatePathLength(String virtualPath) {
    if (virtualPath.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + virtualPath, Project.MSG_INFO);
        return false;
    }

    if (longFileMode.isWarnMode()) {
        log("Entry: " + virtualPath + " longer than "
            + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
        warnAboutLongFileNames();
        return true;
    }

    if (longFileMode.isFailMode()) {
        throw new BuildException(
            "Entry: " + virtualPath + " longer than "
            + TarConstants.NAMELEN + " characters.", getLocation());
    }

    return true;
}

private void warnAboutLongFileNames() {
    if (longWarningGiven) {
        return;
    }

    log("Resulting tar file can only be processed successfully by "
        + "GNU compatible tar commands", Project.MSG_WARN);
    longWarningGiven = true;
}

private TarEntry createTarEntry(Resource resource, String virtualPath,
                                boolean preserveLeadingSlashes) {
    TarEntry entry = new TarEntry(virtualPath, preserveLeadingSlashes);
    entry.setModTime(resource.getLastModified());

    if (resource instanceof ArchiveResource) {
        ArchiveResource archiveResource = (ArchiveResource) resource;
        entry.setMode(archiveResource.getMode());
    }

    if (resource instanceof TarResource) {
        TarResource tarResource = (TarResource) resource;
        entry.setUserName(tarResource.getUserName());
        entry.setUserId(tarResource.getUid());
        entry.setGroupName(tarResource.getGroup());
        entry.setGroupId(tarResource.getGid());
    }

    return entry;
}

private void configureEntry(TarEntry entry, Resource resource,
                            TarFileSet tarFileSet, boolean directory) {
    if (directory) {
        configureDirectoryEntry(entry, tarFileSet);
    } else {
        configureFileEntry(entry, resource, tarFileSet);
    }

    configureOwner(entry, tarFileSet);
}

private void configureFileEntry(TarEntry entry, Resource resource,
                                TarFileSet tarFileSet) {
    if (resource.size() > TarConstants.MAXSIZE) {
        throw new BuildException(
            "Resource: " + resource + " larger than "
            + TarConstants.MAXSIZE + " bytes.");
    }

    entry.setSize(resource.getSize());

    if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
        entry.setMode(tarFileSet.getMode());
    }
}

private void configureDirectoryEntry(TarEntry entry,
                                     TarFileSet tarFileSet) {
    if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        entry.setMode(tarFileSet.getDirMode(getProject()));
    }
}

private void configureOwner(TarEntry entry, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return;
    }

    if (tarFileSet.hasUserNameBeenSet()) {
        entry.setUserName(tarFileSet.getUserName());
    }
    if (tarFileSet.hasGroupBeenSet()) {
        entry.setGroupName(tarFileSet.getGroup());
    }
    if (tarFileSet.hasUserIdBeenSet()) {
        entry.setUserId(tarFileSet.getUid());
    }
    if (tarFileSet.hasGroupIdBeenSet()) {
        entry.setGroupId(tarFileSet.getGid());
    }
}

private void writeEntry(Resource resource, TarOutputStream output,
                        TarEntry entry, boolean directory)
    throws IOException {

    InputStream input = null;
    try {
        output.putNextEntry(entry);

        if (!directory) {
            input = resource.getInputStream();
            copy(input, output);
        }

        output.closeEntry();
    } finally {
        FileUtils.close(input);
    }
}

private void copy(InputStream input, OutputStream output) throws IOException {
    byte[] buffer = new byte[BUFFER_SIZE];
    int count;

    while ((count = input.read(buffer, 0, buffer.length)) != -1) {
        output.write(buffer, 0, count);
    }
}