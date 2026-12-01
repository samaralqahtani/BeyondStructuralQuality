public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }
    
    try {
        String filePath = resolveFilePath(filename);
        if (filePath == null) {
            printParsedFiles();
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }
        
        return processFile(filePath, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    }
    
    return null;
}

private static String resolveFilePath(String filename) throws FileNotFoundException {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }
    
    List<String> paths = buildSearchPaths();
    for (String path : paths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return path + "/" + filename;
        }
    }
    
    return null;
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = getPlatformSeparator();
        for (String path : aiddlPathStr.split(separator)) {
            paths.add(path);
        }
    }
    
    return paths;
}

private static String getPlatformSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static void printParsedFiles() {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
}

private static Term processFile(String filepath, Container db, FunctionRegistry freg) 
        throws FileNotFoundException, ParseException {
    parsedFiles.add(filepath);
    if (verbose) {
        System.out.println("Parsing: " + filepath);
    }
    
    File file = new File(filepath);
    String content = readFileContent(file);
    
    String prevFolder = currentFolder;
    currentFolder = file.getParent();
    
    try {
        InputStream inStream = new ByteArrayInputStream(content.getBytes());
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        
        Term moduleName = aiddlParser.DomainDefinition(db, freg);
        
        Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
        Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
        Parser.pathModuleMap.put(filepath, moduleName);
        
        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        
        return moduleName;
    } finally {
        currentFolder = prevFolder;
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

private static void handleParseException(ParseException e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleFileNotFoundException(FileNotFoundException e) {
    e.printStackTrace();
    System.exit(1);
}