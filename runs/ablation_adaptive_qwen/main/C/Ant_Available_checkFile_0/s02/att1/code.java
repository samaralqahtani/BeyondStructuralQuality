private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        String[] paths = filepath.list();
        for (int i = 0; i < paths.length; ++i) {
            if (checkPath(paths[i])) {
                return true;
            }
        }
    }
    return false;
}

private boolean checkPath(String pathStr) {
    log("Searching " + pathStr, Project.MSG_VERBOSE);
    File path = new File(pathStr);
    
    // Check if path matches directly
    if (path.exists() && (filename.equals(pathStr) || filename.equals(path.getName()))) {
        return checkFileType(path);
    }
    
    // Check parent directory match
    File parent = path.getParentFile();
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return checkDirectoryType(parent);
    }
    
    // Check within directory
    if (path.exists() && path.isDirectory()) {
        if (checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }
    }
    
    // Search parents
    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    
    return false;
}

private boolean checkFileType(File file) {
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

private boolean checkDirectoryType(File directory) {
    if (type == null) {
        log("Found: " + directory, Project.MSG_VERBOSE);
        return true;
    } else if (type.isDir()) {
        log("Found directory: " + directory, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}