public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
    
    try {
        String resolvedFilename = resolveFilePath(filename);
        
        if (!new File(resolvedFilename).exists()) {
            printParsedFiles();
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }
        
        return processFile(resolvedFilename, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    }
    
    return null;
}

private static String resolveFilePath(String filename) {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }
    
    List<String> paths = getSearchPaths();
    for (String path : paths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return path + "/" + filename;
        }
    }
    
    return filename;
}

private static List<String> getSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = getOSSeparator();
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static String getOSSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static Term processFile(String filename, Container db, FunctionRegistry freg) throws ParseException, FileNotFoundException {
    recordParsedFile(filename);
    
    File file = new File(filename);
    String content = readFileContent(file);
    
    String previousFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        InputStream inStream = new ByteArrayInputStream(content.getBytes());
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        
        Term moduleName = aiddlParser.DomainDefinition(db, freg);
        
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

private static String readFileContent(File file) throws FileNotFoundException {
    Scanner scanner = new Scanner(file);
    try {
        scanner.useDelimiter("\\Z");
        return scanner.next();
    } finally {
        scanner.close();
    }
}

private static void updateModuleMaps(Term moduleName, File file) {
    Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(file.getPath(), moduleName);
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

private static void handleFileNotFoundException(FileNotFoundException e) {
    e.printStackTrace();
    System.exit(1);
}