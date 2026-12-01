private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        return checkFilePaths(filepath.list());
    }
}

private boolean checkFilePaths(String[] paths) {
    for (String pathName : paths) {
        log("Searching " + pathName, Project.MSG_VERBOSE);
        File path = new File(pathName);
        if (isPathExistsAndMatchesFilename(path, pathName)) {
            return true;
        }
        File parent = path.getParentFile();
        if (isParentPathExistsAndMatchesFilename(parent)) {
            return true;
        }
        if (isPathExistsAndIsDirectory(path) && checkFileInDirectory(path)) {
            return true;
        }
        if (searchParents && checkFileInParentDirectories(parent)) {
            return true;
        }
    }
    return false;
}

private boolean isPathExistsAndMatchesFilename(File path, String pathName) {
    return path.exists() && (filename.equals(pathName) || filename.equals(path.getName())) && checkFileType(path);
}

private boolean isParentPathExistsAndMatchesFilename(File parent) {
    return parent != null && parent.exists() && filename.equals(parent.getAbsolutePath()) && checkFileType(parent);
}

private boolean isPathExistsAndIsDirectory(File path) {
    return path.exists() && path.isDirectory();
}

private boolean checkFileInDirectory(File path) {
    return checkFile(new File(path, filename), filename + " in " + path);
}

private boolean checkFileInParentDirectories(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}

private boolean checkFileType(File path) {
    if (type == null) {
        log("Found: " + path, Project.MSG_VERBOSE);
        return true;
    } else if ((type.isDir() && path.isDirectory()) || (type.isFile() && path.isFile())) {
        log("Found " + (type.isDir() ? "directory: " : "file: ") + path, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}