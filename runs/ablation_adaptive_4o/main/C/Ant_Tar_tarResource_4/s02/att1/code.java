protected void tarResource(Resource resource, TarOutputStream tarOutputStream, String virtualPath, TarFileSet tarFileSet) throws IOException {
    if (!resource.isExists()) {
        return;
    }

    virtualPath = resolveVirtualPath(resource, virtualPath, tarFileSet);
    if (virtualPath == null) {
        return;
    }

    if (resource.isDirectory() && !virtualPath.endsWith("/")) {
        virtualPath += "/";
    }

    validatePathLength(virtualPath);

    TarEntry tarEntry = createTarEntry(resource, virtualPath, tarFileSet);
    writeResourceToTar(resource, tarOutputStream, tarEntry);
}

private String resolveVirtualPath(Resource resource, String virtualPath, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return virtualPath;
    }

    String fullPath = tarFileSet.getFullpath(this.getProject());
    if (!fullPath.isEmpty()) {
        return fullPath;
    }

    if (virtualPath.isEmpty()) {
        return null;
    }

    String prefix = tarFileSet.getPrefix(this.getProject());
    if (!prefix.isEmpty() && !prefix.endsWith("/")) {
        prefix += "/";
    }

    virtualPath = prefix + virtualPath;

    if (virtualPath.startsWith("/") && !tarFileSet.getPreserveLeadingSlashes()) {
        virtualPath = virtualPath.length() > 1 ? virtualPath.substring(1) : null;
    }

    return virtualPath;
}

private void validatePathLength(String virtualPath) throws BuildException {
    if (virtualPath.length() < TarConstants.NAMELEN) {
        return;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + virtualPath, Project.MSG_INFO);
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + virtualPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed successfully by GNU compatible tar commands", Project.MSG_WARN);
            longWarningGiven = true;
        }
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + virtualPath + " longer than " + TarConstants.NAMELEN + " characters.", getLocation());
    }
}

private TarEntry createTarEntry(Resource resource, String virtualPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = tarFileSet != null && tarFileSet.getPreserveLeadingSlashes();
    TarEntry tarEntry = new TarEntry(virtualPath, preserveLeadingSlashes);
    tarEntry.setModTime(resource.getLastModified());

    if (resource instanceof ArchiveResource) {
        ArchiveResource archiveResource = (ArchiveResource) resource;
        tarEntry.setMode(archiveResource.getMode());
        if (resource instanceof TarResource) {
            TarResource tarResource = (TarResource) resource;
            tarEntry.setUserName(tarResource.getUserName());
            tarEntry.setUserId(tarResource.getUid());
            tarEntry.setGroupName(tarResource.getGroup());
            tarEntry.setGroupId(tarResource.getGid());
        }
    }

    if (!resource.isDirectory()) {
        validateResourceSize(resource);
        tarEntry.setSize(resource.getSize());
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            tarEntry.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        tarEntry.setMode(tarFileSet.getDirMode(this.getProject()));
    }

    setAdditionalTarEntryProperties(tarEntry, tarFileSet);

    return tarEntry;
}

private void validateResourceSize(Resource resource) throws BuildException {
    if (resource.size() > TarConstants.MAXSIZE) {
        throw new BuildException("Resource: " + resource + " larger than " + TarConstants.MAXSIZE + " bytes.");
    }
}

private void setAdditionalTarEntryProperties(TarEntry tarEntry, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return;
    }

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

private void writeResourceToTar(Resource resource, TarOutputStream tarOutputStream, TarEntry tarEntry) throws IOException {
    InputStream inputStream = null;
    try {
        tarOutputStream.putNextEntry(tarEntry);

        if (!resource.isDirectory()) {
            inputStream = resource.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                tarOutputStream.write(buffer, 0, bytesRead);
            }
        }

        tarOutputStream.closeEntry();
    } finally {
        FileUtils.close(inputStream);
    }
}