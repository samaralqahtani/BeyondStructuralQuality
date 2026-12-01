protected void tarResource(Resource resource, TarOutputStream tarOutputStream, String virtualPath, TarFileSet tarFileSet) throws IOException {
    if (!resource.isExists()) {
        return;
    }

    virtualPath = getVirtualPath(tarFileSet, virtualPath);
    boolean preserveLeadingSlashes = getPreserveLeadingSlashes(tarFileSet, virtualPath);
    virtualPath = adjustVirtualPath(resource, virtualPath);

    if (virtualPath.length() >= TarConstants.NAMELEN) {
        handleLongVirtualPath(virtualPath);
    }

    TarEntry tarEntry = createTarEntry(resource, virtualPath, preserveLeadingSlashes, tarFileSet);
    writeTarEntry(resource, tarOutputStream, tarEntry);
}

private String getVirtualPath(TarFileSet tarFileSet, String virtualPath) {
    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(this.getProject());
        if (fullpath.length() > 0) {
            return fullpath;
        } else {
            if (virtualPath.length() <= 0) {
                return virtualPath;
            }
            String prefix = tarFileSet.getPrefix(this.getProject());
            if (prefix.length() > 0 && !prefix.endsWith("/")) {
                prefix = prefix + "/";
            }
            return prefix + virtualPath;
        }
    }
    return virtualPath;
}

private boolean getPreserveLeadingSlashes(TarFileSet tarFileSet, String virtualPath) {
    if (tarFileSet != null) {
        boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();
        if (virtualPath.startsWith("/") && !preserveLeadingSlashes) {
            int length = virtualPath.length();
            if (length <= 1) {
                return false;
            }
            virtualPath = virtualPath.substring(1, length);
        }
        return preserveLeadingSlashes;
    }
    return false;
}

private String adjustVirtualPath(Resource resource, String virtualPath) {
    if (resource.isDirectory() && !virtualPath.endsWith("/")) {
        virtualPath += "/";
    }
    return virtualPath;
}

private void handleLongVirtualPath(String virtualPath) {
    if (longFileMode.isOmitMode()) {
        log("Omitting: " + virtualPath, Project.MSG_INFO);
    } else if (longFileMode.isWarnMode()) {
        logLongVirtualPathWarning(virtualPath);
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + virtualPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
    }
}

private void logLongVirtualPathWarning(String virtualPath) {
    log("Entry: " + virtualPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
    if (!longWarningGiven) {
        log("Resulting tar file can only be processed successfully by GNU compatible tar commands", Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource resource, String virtualPath, boolean preserveLeadingSlashes, TarFileSet tarFileSet) {
    TarEntry tarEntry = new TarEntry(virtualPath, preserveLeadingSlashes);
    tarEntry.setModTime(resource.getLastModified());
    if (resource instanceof ArchiveResource) {
        setTarEntryDetailsFromArchiveResource(tarEntry, (ArchiveResource) resource);
    }
    if (!resource.isDirectory()) {
        setTarEntryDetailsFromNonDirectoryResource(tarEntry, resource, tarFileSet);
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        tarEntry.setMode(tarFileSet.getDirMode(this.getProject()));
    }
    if (tarFileSet != null) {
        setTarEntryDetailsFromTarFileSet(tarEntry, tarFileSet);
    }
    return tarEntry;
}

private void setTarEntryDetailsFromArchiveResource(TarEntry tarEntry, ArchiveResource archiveResource) {
    tarEntry.setMode(archiveResource.getMode());
    if (archiveResource instanceof TarResource) {
        TarResource tarResource = (TarResource) archiveResource;
        tarEntry.setUserName(tarResource.getUserName());
        tarEntry.setUserId(tarResource.getUid());
        tarEntry.setGroupName(tarResource.getGroup());
        tarEntry.setGroupId(tarResource.getGid());
    }
}

private void setTarEntryDetailsFromNonDirectoryResource(TarEntry tarEntry, Resource resource, TarFileSet tarFileSet) {
    if (resource.size() > TarConstants.MAXSIZE) {
        throw new BuildException("Resource: " + resource + " larger than " + TarConstants.MAXSIZE + " bytes.");
    }
    tarEntry.setSize(resource.getSize());
    if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
        tarEntry.setMode(tarFileSet.getMode());
    }
}

private void setTarEntryDetailsFromTarFileSet(TarEntry tarEntry, TarFileSet tarFileSet) {
    if (tarFileSet.hasUserNameBeenSet()) {
        tarEntry.setUserName(tarFileSet.getUserName());
    }
    if (tarFileSet.hasGroupBeenSet()) {
        tarEntry.setGroupName(tarFileSet.getGroup());
    }
    if (tarFileSet.hasUserIdBeenSet()) {
        tarEntry.setUserId(tarFileSet.getUid());
    }
    if (tarFileSet.hasGroupIdBeenSet()) {
        tarEntry.setGroupId(tarFileSet.getGid());
    }
}

private void writeTarEntry(Resource resource, TarOutputStream tarOutputStream, TarEntry tarEntry) throws IOException {
    InputStream inputStream = null;
    try {
        tarOutputStream.putNextEntry(tarEntry);
        if (!resource.isDirectory()) {
            inputStream = resource.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count;
            do {
                tarOutputStream.write(buffer, 0, count);
                count = inputStream.read(buffer, 0, buffer.length);
            } while (count != -1);
        }
        tarOutputStream.closeEntry();
    } finally {
        FileUtils.close(inputStream);
    }
}