private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        String[] paths = filepath.list();
        for (int i = 0; i < paths.length; i++) {
            String pathString = paths[i];
            log("Searching " + pathString, Project.MSG_VERBOSE);
            File path = new File(pathString);
            if (checkPath(path, pathString)) {
                return true;
            }
            File parent = path.getParentFile();
            if (checkParent(parent, pathString)) {
                return true;
            }
            if (checkDirectory(path, parent)) {
                return true;
            }
        }
    }
    return false;
}

private boolean checkPath(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        return logFound(path);
    }
    return false;
}

private boolean checkParent(File parent, String pathString) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return logFound(parent);
    }
    return false;
}

private boolean checkDirectory(File path, File parent) {
    if (path.exists() && path.isDirectory()) {
        if (checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }
    }
    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}

private boolean logFound(File file) {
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