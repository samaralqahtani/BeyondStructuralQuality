protected void tarResource(Resource resource, TarOutputStream tarOutput,
                           String path, TarFileSet tarFileSet)
    throws IOException {

    if (!resource.isExists()) {
        return;
    }

    boolean preserveLeadingSlashes = tarFileSet != null
        && tarFileSet.getPreserveLeadingSlashes();

    path = getArchivePath(path, tarFileSet, preserveLeadingSlashes);
    if (path == null) {
        return;
    }

    boolean directory = resource.isDirectory();
    if (directory && !path.endsWith("/")) {
        path += "/";
    }

    if (!isValidArchivePath(path)) {
        return;
    }

    TarEntry entry = createTarEntry(resource, path, preserveLeadingSlashes);
    configureEntry(entry, resource, tarFileSet, directory);
    writeEntry(resource, entry, tarOutput, directory);
}

private String getArchivePath(String path, TarFileSet tarFileSet,
                              boolean preserveLeadingSlashes) {
    if (tarFileSet == null) {
        return path;
    }

    String fullPath = tarFileSet.getFullpath(getProject());
    if (fullPath.length() > 0) {
        path = fullPath;
    } else {
        if (path.length() == 0) {
            return null;
        }
        path = getArchivePrefix(tarFileSet) + path;
    }

    if (path.startsWith("/") && !preserveLeadingSlashes) {
        return path.length() == 1 ? null : path.substring(1);
    }

    return path;
}

private String getArchivePrefix(TarFileSet tarFileSet) {
    String prefix = tarFileSet.getPrefix(getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix += "/";
    }
    return prefix;
}

private boolean isValidArchivePath(String path) {
    if (path.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + path, Project.MSG_INFO);
        return false;
    }

    if (longFileMode.isWarnMode()) {
        warnAboutLongPath(path);
        return true;
    }

    if (longFileMode.isFailMode()) {
        throw new BuildException(
            "Entry: " + path + " longer than " + TarConstants.NAMELEN
            + "characters.", getLocation());
    }

    return true;
}

private void warnAboutLongPath(String path) {
    log("Entry: " + path + " longer than " + TarConstants.NAMELEN
        + " characters.", Project.MSG_WARN);

    if (!longWarningGiven) {
        log("Resulting tar file can only be processed successfully by "
            + "GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource resource, String path,
                                boolean preserveLeadingSlashes) {
    TarEntry entry = new TarEntry(path, preserveLeadingSlashes);
    entry.setModTime(resource.getLastModified());

    if (resource instanceof ArchiveResource) {
        entry.setMode(((ArchiveResource) resource).getMode());
    }
    if (resource instanceof TarResource) {
        copyTarResourceMetadata(entry, (TarResource) resource);
    }

    return entry;
}

private void copyTarResourceMetadata(TarEntry entry, TarResource resource) {
    entry.setUserName(resource.getUserName());
    entry.setUserId(resource.getUid());
    entry.setGroupName(resource.getGroup());
    entry.setGroupId(resource.getGid());
}

private void configureEntry(TarEntry entry, Resource resource,
                            TarFileSet tarFileSet, boolean directory) {
    if (directory) {
        configureDirectoryEntry(entry, tarFileSet);
    } else {
        configureFileEntry(entry, resource, tarFileSet);
    }

    if (tarFileSet != null) {
        applyOwnerOverrides(entry, tarFileSet);
    }
}

private void configureFileEntry(TarEntry entry, Resource resource,
                                TarFileSet tarFileSet) {
    long size = resource.getSize();
    if (size > TarConstants.MAXSIZE) {
        throw new BuildException(
            "Resource: " + resource + " larger than "
            + TarConstants.MAXSIZE + " bytes.");
    }

    entry.setSize(size);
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

private void applyOwnerOverrides(TarEntry entry, TarFileSet tarFileSet) {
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

private void writeEntry(Resource resource, TarEntry entry,
                        TarOutputStream tarOutput, boolean directory)
    throws IOException {

    InputStream input = null;
    try {
        tarOutput.putNextEntry(entry);
        if (!directory) {
            input = resource.getInputStream();
            copy(input, tarOutput);
        }
        tarOutput.closeEntry();
    } finally {
        FileUtils.close(input);
    }
}

private void copy(InputStream input, OutputStream output)
    throws IOException {

    byte[] buffer = new byte[BUFFER_SIZE];
    int count;
    while ((count = input.read(buffer, 0, buffer.length)) != -1) {
        output.write(buffer, 0, count);
    }
}