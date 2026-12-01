protected void tarResource(Resource resource, TarOutputStream output,
                           String path, TarFileSet tarFileSet)
    throws IOException {

    if (!resource.isExists()) {
        return;
    }

    boolean preserveLeadingSlashes = tarFileSet != null
        && tarFileSet.getPreserveLeadingSlashes();

    path = resolveArchivePath(path, tarFileSet, preserveLeadingSlashes);
    if (path == null) {
        return;
    }

    boolean directory = resource.isDirectory();
    if (directory && !path.endsWith("/")) {
        path += "/";
    }

    if (!acceptLongPath(path)) {
        return;
    }

    TarEntry entry = createTarEntry(resource, path, preserveLeadingSlashes);
    applyFileSetAttributes(entry, resource, tarFileSet, directory);
    writeEntry(resource, output, entry, directory);
}

private String resolveArchivePath(String path, TarFileSet tarFileSet,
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

        String prefix = tarFileSet.getPrefix(getProject());
        if (prefix.length() > 0 && !prefix.endsWith("/")) {
            prefix += "/";
        }
        path = prefix + path;
    }

    if (path.startsWith("/") && !preserveLeadingSlashes) {
        if (path.length() <= 1) {
            return null;
        }
        path = path.substring(1);
    }

    return path;
}

private boolean acceptLongPath(String path) {
    if (path.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + path, Project.MSG_INFO);
        return false;
    }

    if (longFileMode.isWarnMode()) {
        log("Entry: " + path + " longer than " + TarConstants.NAMELEN
            + " characters.", Project.MSG_WARN);
        warnAboutLongFileNames();
        return true;
    }

    if (longFileMode.isFailMode()) {
        throw new BuildException(
            "Entry: " + path + " longer than " + TarConstants.NAMELEN
            + "characters.", getLocation());
    }

    return true;
}

private void warnAboutLongFileNames() {
    if (longWarningGiven) {
        return;
    }

    log("Resulting tar file can only be processed successfully by GNU "
        + "compatible tar commands", Project.MSG_WARN);
    longWarningGiven = true;
}

private TarEntry createTarEntry(Resource resource, String path,
                                boolean preserveLeadingSlashes) {
    TarEntry entry = new TarEntry(path, preserveLeadingSlashes);
    entry.setModTime(resource.getLastModified());

    if (resource instanceof ArchiveResource) {
        entry.setMode(((ArchiveResource) resource).getMode());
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

private void applyFileSetAttributes(TarEntry entry, Resource resource,
                                    TarFileSet tarFileSet,
                                    boolean directory) {
    if (directory) {
        applyDirectoryMode(entry, tarFileSet);
    } else {
        applyFileAttributes(entry, resource, tarFileSet);
    }

    applyOwnerAttributes(entry, tarFileSet);
}

private void applyFileAttributes(TarEntry entry, Resource resource,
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

private void applyDirectoryMode(TarEntry entry, TarFileSet tarFileSet) {
    if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        entry.setMode(tarFileSet.getDirMode(getProject()));
    }
}

private void applyOwnerAttributes(TarEntry entry, TarFileSet tarFileSet) {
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

private void copy(InputStream input, TarOutputStream output)
    throws IOException {

    byte[] buffer = new byte[BUFFER_SIZE];
    int count;
    while ((count = input.read(buffer, 0, buffer.length)) != -1) {
        output.write(buffer, 0, count);
    }
}