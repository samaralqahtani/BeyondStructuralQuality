private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    for (int i = 0; i < paths.length; i++) {
        String pathStr = paths[i];
        log("Searching " + pathStr, Project.MSG_VERBOSE);
        File path = new File(pathStr);

        if (isMatchingPath(path, pathStr)) {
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

private boolean isMatchingPath(File path, String pathStr) {
    if (path.exists() && (filename.equals(pathStr) || filename.equals(path.getName()))) {
        return logAndReturn(path);
    }
    return false;
}

private boolean isMatchingParent(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return logAndReturn(parent);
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

private boolean logAndReturn(File file) {
    if (type == null) {
        log("Found: " + file, Project.MSG_VERBOSE);
        return true;
    } else if (type.isDir() && file.isDirectory()) {
        log("Found directory: " + file, Project.MSG_VERBOSE);
        return true;
    } else if (type.isFile() && file.isFile()) {
        log("Found file: " + file, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}