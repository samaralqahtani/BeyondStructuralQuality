public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
    
    try {
        String resolvedFilename = resolveFilePath(filename);
        File file = new File(resolvedFilename);
        
        if (!file.exists()) {
            printParsedFiles();
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }
        
        return processFile(file, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (IOException e) {
        handleIOException(e);
    }
    
    return null;
}

private static String resolveFilePath(String filename) throws IOException {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }
    
    List<String> paths = getSearchPaths();
    for (String path : paths) {
        file = new File(path, filename);
        if (file.exists()) {
            return file.getCanonicalPath();
        }
    }
    
    return filename;
}

private static List<String> getSearchPaths() {
    List<String> paths = new ArrayList<>();
    if (currentFolder != null) {
        paths.add(currentFolder);
    }
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = getOSSeparator();
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static String getOSSeparator() {
    String os = System.getProperty("os.name", "").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static Term processFile(File file, Container db, FunctionRegistry freg) throws ParseException, IOException {
    recordParsedFile(file.getPath());
    
    String content = readFileContent(file);
    String previousFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        Term moduleName = parseContent(content, db, freg, file);
        updateModuleMaps(moduleName, file);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        
        return moduleName;
    } finally {
        currentFolder = previousFolder;
    }
}

private static void recordParsedFile(String filename) {
    parsedFiles.add(filename);
    if (verbose) {
        System.out.println("Parsing: " + filename);
    }
}

private static String readFileContent(File file) throws IOException {
    return new String(Files.readAllBytes(Paths.get(file.toURI())));
}

private static Term parseContent(String content, Container db, FunctionRegistry freg, File file) throws ParseException {
    try (InputStream inStream = new ByteArrayInputStream(content.getBytes())) {
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        return aiddlParser.DomainDefinition(db, freg);
    }
}

private static void updateModuleMaps(Term moduleName, File file) throws IOException {
    Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(file.getCanonicalPath(), moduleName);
}

private static void printParsedFiles() {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
}

private static void handleParseException(ParseException e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleIOException(IOException e) {
    e.printStackTrace();
    System.exit(1);
}