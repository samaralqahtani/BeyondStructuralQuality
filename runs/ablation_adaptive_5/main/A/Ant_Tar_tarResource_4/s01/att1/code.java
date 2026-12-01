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

    if (resource.isDirectory() && !entryPath.endsWith("/")) {
        entryPath += "/";
    }

    if (!isPathAccepted(entryPath)) {
        return;
    }

    boolean preserveLeadingSlashes =
            fileSet != null && fileSet.getPreserveLeadingSlashes();
    TarEntry entry = createTarEntry(
            resource, entryPath, preserveLeadingSlashes, fileSet);

    writeEntry(resource, entry, output);
}

private String resolveEntryPath(String virtualPath, TarFileSet fileSet) {
    if (fileSet == null) {
        return virtualPath;
    }

    String fullPath = fileSet.getFullpath(getProject());
    if (!fullPath.isEmpty()) {
        virtualPath = fullPath;
    } else {
        if (virtualPath.isEmpty()) {
            return null;
        }

        String prefix = fileSet.getPrefix(getProject());
        if (!prefix.isEmpty() && !prefix.endsWith("/")) {
            prefix += "/";
        }
        virtualPath = prefix + virtualPath;
    }

    if (virtualPath.startsWith("/")
            && !fileSet.getPreserveLeadingSlashes()) {
        return virtualPath.length() == 1 ? null : virtualPath.substring(1);
    }

    return virtualPath;
}

private boolean isPathAccepted(String path) {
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
                "Entry: " + path + " longer than "
                        + TarConstants.NAMELEN + " characters.",
                getLocation());
    }

    return true;
}

private void warnAboutLongPath(String path) {
    log("Entry: " + path + " longer than "
            + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);

    if (!longWarningGiven) {
        log("Resulting tar file can only be processed successfully "
                + "by GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource resource, String path,
                                boolean preserveLeadingSlashes,
                                TarFileSet fileSet) {
    TarEntry entry = new TarEntry(path, preserveLeadingSlashes);
    entry.setModTime(resource.getLastModified());

    applyResourceMetadata(resource, entry);
    applyFileSetMetadata(resource, entry, fileSet);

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
                                  TarFileSet fileSet) {
    if (resource.isDirectory()) {
        if (fileSet != null && fileSet.hasDirModeBeenSet()) {
            entry.setMode(fileSet.getDirMode(getProject()));
        }
    } else {
        validateResourceSize(resource);
        entry.setSize(resource.getSize());

        if (fileSet != null && fileSet.hasFileModeBeenSet()) {
            entry.setMode(fileSet.getMode());
        }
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

private void writeEntry(Resource resource, TarEntry entry,
                        TarOutputStream output) throws IOException {
    output.putNextEntry(entry);

    if (!resource.isDirectory()) {
        copyResource(resource, output);
    }

    output.closeEntry();
}

private void copyResource(Resource resource, TarOutputStream output)
        throws IOException {
    InputStream input = null;
    try {
        input = resource.getInputStream();
        byte[] buffer = new byte[BUFFER_SIZE];
        int count;

        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
    } finally {
        FileUtils.close(input);
    }
}