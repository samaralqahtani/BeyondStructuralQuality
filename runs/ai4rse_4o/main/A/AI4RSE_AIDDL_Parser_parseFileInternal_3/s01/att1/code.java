public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    String separator = determinePathSeparator();
    String aiddlPathStr = System.getenv("AIDDL_PATH");

    try {
        File file = locateFile(filename, aiddlPathStr, separator);
        if (file == null) {
            handleFileNotFound(filename, aiddlPathStr);
        }

        if (parsedFiles.contains(filename)) {
            logVerbose("Already parsed: " + filename);
            return pathModuleMap.get(filename);
        }

        parsedFiles.add(filename);
        logVerbose("Parsing: " + filename);

        String content = readFileContent(file);
        String prevFolder = currentFolder;
        currentFolder = file.getParent();

        Term moduleName = parseContent(content, db, freg, file);
        currentFolder = prevFolder;

        return moduleName;
    } catch (ParseException | FileNotFoundException e) {
        handleException(e, filename);
    }
    return null;
}

private static String determinePathSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static File locateFile(String filename, String aiddlPathStr, String separator) {
    File file = new File(filename);
    if (file.exists()) {
        return file;
    }

    List<String> searchPaths = buildSearchPaths(aiddlPathStr, separator);
    for (String path : searchPaths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file;
        }
    }
    return null;
}

private static List<String> buildSearchPaths(String aiddlPathStr, String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    if (aiddlPathStr != null) {
        paths.addAll(Arrays.asList(aiddlPathStr.split(separator)));
    }
    return paths;
}

private static void handleFileNotFound(String filename, String aiddlPathStr) throws FileNotFoundException {
    parsedFiles.forEach(System.err::println);
    throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + aiddlPathStr + ")");
}

private static String readFileContent(File file) throws FileNotFoundException {
    try (Scanner scanner = new Scanner(file)) {
        scanner.useDelimiter("\\Z");
        return scanner.next();
    }
}

private static Term parseContent(String content, Container db, FunctionRegistry freg, File file) throws ParseException {
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    AIDDLParser aiddlParser = new AIDDLParser(inStream);

    Term moduleName = aiddlParser.DomainDefinition(db, freg);
    updateParserMaps(moduleName, file);

    if (open) {
        throw new ParseException("Unclosed expression in: " + file);
    }

    return moduleName;
}

private static void updateParserMaps(Term moduleName, File file) {
    String filePath = file.getAbsolutePath();
    String parentPath = file.getAbsoluteFile().getParent() + "/";

    Parser.modulePathMap.put(moduleName, parentPath);
    Parser.moduleFileMap.put(moduleName, filePath);
    Parser.pathModuleMap.put(filePath, moduleName);
}

private static void handleException(Exception e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void logVerbose(String message) {
    if (verbose) {
        System.out.println(message);
    }
}