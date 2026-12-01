protected void tarResource(Resource resource, TarOutputStream output,
                           String virtualPath, TarFileSet tarFileSet)
    throws IOException {

    if (!resource.isExists()) {
        return;
    }

    boolean preserveLeadingSlashes = tarFileSet != null
        && tarFileSet.getPreserveLeadingSlashes();

    String archivePath = getArchivePath(virtualPath, tarFileSet,
                                        preserveLeadingSlashes);
    if (archivePath == null) {
        return;
    }

    if (resource.isDirectory() && !archivePath.endsWith("/")) {
        archivePath += "/";
    }

    if (!isValidArchivePath(archivePath)) {
        return;
    }

    TarEntry entry = createTarEntry(resource, archivePath,
                                    preserveLeadingSlashes, tarFileSet);
    writeEntry(resource, entry, output);
}

private String getArchivePath(String virtualPath, TarFileSet tarFileSet,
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
            prefix += "/";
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

private boolean isValidArchivePath(String archivePath) {
    if (archivePath.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + archivePath, Project.MSG_INFO);
        return false;
    }

    if (longFileMode.isWarnMode()) {
        warnAboutLongPath(archivePath);
    } else if (longFileMode.isFailMode()) {
        throw new BuildException(
            "Entry: " + archivePath + " longer than "
            + TarConstants.NAMELEN + " characters.", getLocation());
    }

    return true;
}

private void warnAboutLongPath(String archivePath) {
    log("Entry: " + archivePath + " longer than "
        + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);

    if (!longWarningGiven) {
        log("Resulting tar file can only be processed successfully by "
            + "GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource resource, String archivePath,
                                boolean preserveLeadingSlashes,
                                TarFileSet tarFileSet) {
    TarEntry entry = new TarEntry(archivePath, preserveLeadingSlashes);
    entry.setModTime(resource.getLastModified());

    applyResourceMetadata(resource, entry);
    applyFileSetMetadata(resource, entry, tarFileSet);

    return entry;
}

private void applyResourceMetadata(Resource resource, TarEntry entry) {
    if (!(resource instanceof ArchiveResource)) {
        return;
    }

    ArchiveResource archiveResource = (ArchiveResource) resource;
    entry.setMode(archiveResource.getMode());

    if (resource instanceof TarResource) {
        TarResource tarResource = (TarResource) resource;
        entry.setUserName(tarResource.getUserName());
        entry.setUserId(tarResource.getUid());
        entry.setGroupName(tarResource.getGroup());
        entry.setGroupId(tarResource.getGid());
    }
}

private void applyFileSetMetadata(Resource resource, TarEntry entry,
                                  TarFileSet tarFileSet) {
    if (resource.isDirectory()) {
        applyDirectoryMode(entry, tarFileSet);
    } else {
        applyFileSizeAndMode(resource, entry, tarFileSet);
    }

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

private void applyFileSizeAndMode(Resource resource, TarEntry entry,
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

private void writeEntry(Resource resource, TarEntry entry,
                        TarOutputStream output) throws IOException {
    InputStream input = null;
    try {
        output.putNextEntry(entry);

        if (!resource.isDirectory()) {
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