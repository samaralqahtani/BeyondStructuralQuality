private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    for (String pathString : filepath.list()) {
        log("Searching " + pathString, Project.MSG_VERBOSE);
        File path = new File(pathString);

        if (isMatchingPath(path, pathString)) {
            return true;
        }

        File parent = path.getParentFile();
        if (isMatchingParent(parent)) {
            return true;
        }

        if (isMatchingDirectory(path)) {
            return true;
        }

        if (searchParents && isMatchingParentHierarchy(parent)) {
            return true;
        }
    }
    return false;
}

private boolean isMatchingPath(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        return logAndReturn(path, type == null || (type.isDir() && path.isDirectory()) || (type.isFile() && path.isFile()));
    }
    return false;
}

private boolean isMatchingParent(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return logAndReturn(parent, type == null || type.isDir());
    }
    return false;
}

private boolean isMatchingDirectory(File path) {
    if (path.exists() && path.isDirectory()) {
        return checkFile(new File(path, filename), filename + " in " + path);
    }
    return false;
}

private boolean isMatchingParentHierarchy(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}

private boolean logAndReturn(File file, boolean condition) {
    if (condition) {
        log("Found: " + file, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}