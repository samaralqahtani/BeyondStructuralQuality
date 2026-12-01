public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    String resolvedFilename = resolveFilePath(filename);
    if (resolvedFilename == null) {
        handleFileNotFound(filename);
    }

    if (parsedFiles.contains(resolvedFilename)) {
        return handleAlreadyParsedFile(resolvedFilename);
    }

    parsedFiles.add(resolvedFilename);
    logParsingFile(resolvedFilename);

    return parseFileContent(resolvedFilename, db, freg);
}

private static String resolveFilePath(String filename) {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }

    List<String> searchPaths = buildSearchPaths();
    for (String path : searchPaths) {
        file = new File(path + File.separator + filename);
        if (file.exists()) {
            return file.getAbsolutePath();
        }
    }

    return null;
}

private static List<String> buildSearchPaths() {
    List<String> searchPaths = new ArrayList<>();
    searchPaths.add(currentFolder);

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = determinePathSeparator();
        Collections.addAll(searchPaths, aiddlPathStr.split(separator));
    }

    return searchPaths;
}

private static String determinePathSeparator() {
    return System.getProperty("os.name").toLowerCase().contains("win") ? ";" : ":";
}

private static void handleFileNotFound(String filename) {
    logParsedFiles();
    throw new RuntimeException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
}

private static void logParsedFiles() {
    parsedFiles.forEach(System.err::println);
}

private static Term handleAlreadyParsedFile(String filename) {
    if (verbose) {
        System.out.println("Already parsed: " + filename);
    }
    return pathModuleMap.get(filename);
}

private static void logParsingFile(String filename) {
    if (verbose) {
        System.out.println("Parsing: " + filename);
    }
}

private static Term parseFileContent(String filename, Container db, FunctionRegistry freg) {
    try (Scanner scanner = new Scanner(new File(filename))) {
        String content = readFileContent(scanner);

        String previousFolder = currentFolder;
        currentFolder = new File(filename).getParent();

        Term moduleName = parseContent(content, db, freg, filename);

        currentFolder = previousFolder;
        return moduleName;
    } catch (IOException | ParseException e) {
        handleParsingException(filename, e);
    }
    return null;
}

private static String readFileContent(Scanner scanner) {
    scanner.useDelimiter("\\Z");
    return scanner.next();
}

private static Term parseContent(String content, Container db, FunctionRegistry freg, String filename) throws ParseException {
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    AIDDLParser aiddlParser = new AIDDLParser(inStream);

    Term moduleName = aiddlParser.DomainDefinition(db, freg);
    updateModuleMaps(moduleName, filename);

    if (open) {
        throw new ParseException("Unclosed expression in: " + filename);
    }

    return moduleName;
}

private static void updateModuleMaps(Term moduleName, String filename) {
    File file = new File(filename);
    modulePathMap.put(moduleName, file.getParent() + File.separator);
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(filename, moduleName);
}

private static void handleParsingException(String filename, Exception e) {
    System.err.println("Error in file: " + filename);
    e.printStackTrace();
    System.exit(1);
}