public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
    
    try {
        File file = locateFile(filename);
        if (!file.exists()) {
            reportMissingFile(filename);
        }
        
        return parseAndRegisterFile(file, db, freg);
    } catch (Exception e) {
        handleParsingError(e, filename);
        return null;
    }
}

private static File locateFile(String filename) throws IOException {
    File file = new File(filename);
    if (file.exists()) {
        return file;
    }
    
    return searchInPaths(filename);
}

private static File searchInPaths(String filename) throws IOException {
    List<String> searchPaths = buildSearchPathList();
    
    for (String path : searchPaths) {
        File candidate = new File(path, filename);
        if (candidate.exists()) {
            return candidate.getCanonicalFile();
        }
    }
    
    return new File(filename);
}

private static List<String> buildSearchPathList() {
    List<String> paths = new ArrayList<>();
    
    if (currentFolder != null) {
        paths.add(currentFolder);
    }
    
    String aiddlPathEnv = System.getenv("AIDDL_PATH");
    if (aiddlPathEnv != null) {
        String separator = getPathSeparator();
        Collections.addAll(paths, aiddlPathEnv.split(separator));
    }
    
    return paths;
}

private static String getPathSeparator() {
    String osName = System.getProperty("os.name", "").toLowerCase();
    return osName.contains("win") ? ";" : ":";
}

private static void reportMissingFile(String filename) throws FileNotFoundException {
    for (String parsedFile : parsedFiles) {
        System.err.println(parsedFile);
    }
    throw new FileNotFoundException(
        "Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")"
    );
}

private static Term parseAndRegisterFile(File file, Container db, FunctionRegistry freg) 
        throws IOException, ParseException {
    String filePath = file.getCanonicalPath();
    
    // Track parsing
    parsedFiles.add(filePath);
    if (verbose) {
        System.out.println("Parsing: " + filePath);
    }
    
    // Read and parse content
    String content = readFileContent(file);
    String previousFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        Term moduleName = parseContent(content, db, freg);
        registerModule(moduleName, file, filePath);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        
        return moduleName;
    } finally {
        currentFolder = previousFolder;
    }
}

private static String readFileContent(File file) throws IOException {
    return new String(Files.readAllBytes(Paths.get(file.toURI())));
}

private static Term parseContent(String content, Container db, FunctionRegistry freg) 
        throws ParseException {
    try (InputStream inputStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser parser = new AIDDLParser(inputStream);
        return parser.DomainDefinition(db, freg);
    } catch (IOException e) {
        // This should never happen with ByteArrayInputStream
        throw new RuntimeException("Unexpected IO error during parsing", e);
    }
}

private static void registerModule(Term moduleName, File file, String filePath) 
        throws IOException {
    modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    moduleFileMap.put(moduleName, file.getAbsolutePath());
    pathModuleMap.put(filePath, moduleName);
}

private static void handleParsingError(Exception e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}