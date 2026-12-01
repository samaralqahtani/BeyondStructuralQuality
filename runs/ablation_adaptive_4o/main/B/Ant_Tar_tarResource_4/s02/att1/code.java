protected void tarResource(Resource resource, TarOutputStream tarOutputStream, String virtualPath, TarFileSet tarFileSet) throws IOException {
    if (!resource.isExists()) {
        return;
    }

    virtualPath = adjustVirtualPath(resource, virtualPath, tarFileSet);
    if (virtualPath == null) {
        return;
    }

    if (virtualPath.length() >= TarConstants.NAMELEN) {
        handleLongFileName(virtualPath);
    }

    TarEntry tarEntry = createTarEntry(resource, virtualPath, tarFileSet);
    writeResourceToTar(resource, tarOutputStream, tarEntry);
}

private String adjustVirtualPath(Resource resource, String virtualPath, TarFileSet tarFileSet) {
    if (tarFileSet != null) {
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
            virtualPath = virtualPath.substring(1);
            if (virtualPath.isEmpty()) {
                return null;
            }
        }
    }

    if (resource.isDirectory() && !virtualPath.endsWith("/")) {
        virtualPath += "/";
    }

    return virtualPath;
}

private void handleLongFileName(String virtualPath) throws BuildException {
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
        if (resource.size() > TarConstants.MAXSIZE) {
            throw new BuildException("Resource: " + resource + " larger than " + TarConstants.MAXSIZE + " bytes.");
        }
        tarEntry.setSize(resource.getSize());
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            tarEntry.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        tarEntry.setMode(tarFileSet.getDirMode(this.getProject()));
    }

    if (tarFileSet != null) {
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

    return tarEntry;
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