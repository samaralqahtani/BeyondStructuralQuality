public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    String resolvedFilename = resolveFilePath(filename);

    if (resolvedFilename == null) {
        handleFileNotFoundError(filename);
        return null;
    }

    if (parsedFiles.contains(resolvedFilename)) {
        logAlreadyParsedFile(resolvedFilename);
        return pathModuleMap.get(resolvedFilename);
    }

    parsedFiles.add(resolvedFilename);
    logParsingFile(resolvedFilename);

    return parseAndRegisterModule(resolvedFilename, db, freg);
}

private static String resolveFilePath(String filename) {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }

    List<String> searchPaths = buildSearchPaths();
    return searchPaths.stream()
            .map(path -> Paths.get(path, filename).toString())
            .filter(path -> new File(path).exists())
            .findFirst()
            .orElse(null);
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = determinePathSeparator();
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    return paths;
}

private static String determinePathSeparator() {
    return System.getProperty("os.name").toLowerCase().contains("win") ? ";" : ":";
}

private static void handleFileNotFoundError(String filename) {
    System.err.println("File not found: " + filename);
    parsedFiles.forEach(System.err::println);
    throw new RuntimeException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
}

private static void logAlreadyParsedFile(String filename) {
    if (verbose) {
        System.out.println("Already parsed: " + filename);
    }
}

private static void logParsingFile(String filename) {
    if (verbose) {
        System.out.println("Parsing: " + filename);
    }
}

private static Term parseAndRegisterModule(String filename, Container db, FunctionRegistry freg) {
    try (Scanner scanner = new Scanner(new File(filename))) {
        String content = readFileContent(scanner);
        String prevFolder = updateCurrentFolder(filename);

        Term moduleName = parseModuleContent(content, db, freg, filename);

        restorePreviousFolder(prevFolder);
        return moduleName;
    } catch (IOException | ParseException e) {
        handleError(filename, e);
        return null;
    }
}

private static String readFileContent(Scanner scanner) {
    scanner.useDelimiter("\\Z");
    return scanner.hasNext() ? scanner.next() : "";
}

private static String updateCurrentFolder(String filename) {
    String prevFolder = currentFolder;
    currentFolder = new File(filename).getParent();
    return prevFolder;
}

private static Term parseModuleContent(String content, Container db, FunctionRegistry freg, String filename) throws ParseException {
    try (InputStream inStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser aiddlParser = new AIDDLParser(inStream);

        Term moduleName = aiddlParser.DomainDefinition(db, freg);
        registerModule(moduleName, filename);

        if (open) {
            throw new ParseException("Unclosed expression in: " + filename);
        }

        return moduleName;
    }
}

private static void registerModule(Term moduleName, String filename) {
    File file = new File(filename);
    modulePathMap.put(moduleName, file.getParent() + "/");
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(filename, moduleName);
}

private static void restorePreviousFolder(String prevFolder) {
    currentFolder = prevFolder;
}

private static void handleError(String filename, Exception e) {
    System.err.println("Error in file: " + filename);
    e.printStackTrace();
    System.exit(1);
}