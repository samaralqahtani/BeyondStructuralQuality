public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    String separator = determinePathSeparator();
    String resolvedFilename = resolveFilePath(filename, separator);

    if (resolvedFilename == null) {
        logParsedFiles();
        throw new RuntimeException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
    }

    if (parsedFiles.contains(resolvedFilename)) {
        if (verbose) {
            System.out.println("Already parsed: " + resolvedFilename);
        }
        return pathModuleMap.get(resolvedFilename);
    }

    parsedFiles.add(resolvedFilename);
    if (verbose) {
        System.out.println("Parsing: " + resolvedFilename);
    }

    return parseFileContent(resolvedFilename, db, freg);
}

private static String determinePathSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static String resolveFilePath(String filename, String separator) {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }

    List<String> searchPaths = buildSearchPaths(separator);
    for (String path : searchPaths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file.getAbsolutePath();
        }
    }
    return null;
}

private static List<String> buildSearchPaths(String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    return paths;
}

private static void logParsedFiles() {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
}

private static Term parseFileContent(String filename, Container db, FunctionRegistry freg) {
    try (Scanner scanner = new Scanner(new File(filename))) {
        scanner.useDelimiter("\\Z");
        String content = scanner.next();

        String prevFolder = currentFolder;
        currentFolder = new File(filename).getParent();

        InputStream inStream = new ByteArrayInputStream(content.getBytes());
        AIDDLParser aiddlParser = new AIDDLParser(inStream);

        Term moduleName = aiddlParser.DomainDefinition(db, freg);

        updateModuleMaps(moduleName, filename);

        if (open) {
            throw new ParseException("Unclosed expression in: " + filename);
        }

        currentFolder = prevFolder;
        return moduleName;
    } catch (IOException | ParseException e) {
        handleError(filename, e);
    }
    return null;
}

private static void updateModuleMaps(Term moduleName, String filename) {
    File file = new File(filename);
    modulePathMap.put(moduleName, file.getParent() + "/");
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(filename, moduleName);
}

private static void handleError(String filename, Exception e) {
    System.err.println("Error in file: " + filename);
    e.printStackTrace();
    System.exit(1);
}