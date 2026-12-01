protected void tarResource(Resource resource, TarOutputStream output,
                           String virtualPath, TarFileSet fileSet)
        throws IOException {
    if (!resource.isExists()) {
        return;
    }

    String entryPath = resolveEntryPath(virtualPath, fileSet);
    if (entryPath == null) {
        return;
    }

    boolean directory = resource.isDirectory();
    if (directory && !entryPath.endsWith("/")) {
        entryPath += "/";
    }

    if (!validateEntryPath(entryPath)) {
        return;
    }

    boolean preserveLeadingSlashes =
            fileSet != null && fileSet.getPreserveLeadingSlashes();
    TarEntry entry = createTarEntry(
            resource, entryPath, preserveLeadingSlashes, fileSet, directory);

    writeTarEntry(resource, output, entry, directory);
}

private String resolveEntryPath(String virtualPath, TarFileSet fileSet) {
    if (fileSet == null) {
        return virtualPath;
    }

    String fullPath = fileSet.getFullpath(getProject());
    String entryPath;

    if (!fullPath.isEmpty()) {
        entryPath = fullPath;
    } else {
        if (virtualPath.isEmpty()) {
            return null;
        }

        String prefix = fileSet.getPrefix(getProject());
        if (!prefix.isEmpty() && !prefix.endsWith("/")) {
            prefix += "/";
        }
        entryPath = prefix + virtualPath;
    }

    if (entryPath.startsWith("/")
            && !fileSet.getPreserveLeadingSlashes()) {
        return entryPath.length() == 1 ? null : entryPath.substring(1);
    }

    return entryPath;
}

private boolean validateEntryPath(String entryPath) {
    if (entryPath.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + entryPath, Project.MSG_INFO);
        return false;
    }

    if (longFileMode.isWarnMode()) {
        warnAboutLongEntry(entryPath);
        return true;
    }

    if (longFileMode.isFailMode()) {
        throw new BuildException(
                "Entry: " + entryPath + " longer than "
                        + TarConstants.NAMELEN + " characters.",
                getLocation());
    }

    return true;
}

private void warnAboutLongEntry(String entryPath) {
    log("Entry: " + entryPath + " longer than "
            + TarConstants.NAMELEN + " characters.",
            Project.MSG_WARN);

    if (!longWarningGiven) {
        log("Resulting tar file can only be processed successfully "
                + "by GNU compatible tar commands",
                Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource resource, String entryPath,
                                boolean preserveLeadingSlashes,
                                TarFileSet fileSet, boolean directory) {
    TarEntry entry = new TarEntry(entryPath, preserveLeadingSlashes);
    entry.setModTime(resource.getLastModified());

    applyResourceMetadata(resource, entry);
    applyFileSetMetadata(resource, entry, fileSet, directory);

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
                                  TarFileSet fileSet, boolean directory) {
    if (!directory) {
        validateResourceSize(resource);
        entry.setSize(resource.getSize());

        if (fileSet != null && fileSet.hasFileModeBeenSet()) {
            entry.setMode(fileSet.getMode());
        }
    } else if (fileSet != null && fileSet.hasDirModeBeenSet()) {
        entry.setMode(fileSet.getDirMode(getProject()));
    }

    if (fileSet == null) {
        return;
    }

    if (fileSet.hasUserNameBeenSet()) {
        entry.setUserName(fileSet.getUserName());
    }
    if (fileSet.hasGroupBeenSet()) {
        entry.setGroupName(fileSet.getGroup());
    }
    if (fileSet.hasUserIdBeenSet()) {
        entry.setUserId(fileSet.getUid());
    }
    if (fileSet.hasGroupIdBeenSet()) {
        entry.setGroupId(fileSet.getGid());
    }
}

private void validateResourceSize(Resource resource) {
    if (resource.size() > TarConstants.MAXSIZE) {
        throw new BuildException(
                "Resource: " + resource + " larger than "
                        + TarConstants.MAXSIZE + " bytes.");
    }
}

private void writeTarEntry(Resource resource, TarOutputStream output,
                           TarEntry entry, boolean directory)
        throws IOException {
    InputStream input = null;
    try {
        output.putNextEntry(entry);

        if (!directory) {
            input = resource.getInputStream();
            copyToTar(input, output);
        }

        output.closeEntry();
    } finally {
        FileUtils.close(input);
    }
}

private void copyToTar(InputStream input, TarOutputStream output)
        throws IOException {
    byte[] buffer = new byte[BUFFER_SIZE];
    int count;

    while ((count = input.read(buffer, 0, buffer.length)) != -1) {
        output.write(buffer, 0, count);
    }
}