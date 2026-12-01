public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        File file = locateFile(filename);
        
        if (!file.exists()) {
            printParsedFiles();
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }

        return processFile(file, filename, db, freg);
    } catch (ParseException e) {
        handleParseException(filename, e);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    }
    
    return null;
}

private static File locateFile(String filename) {
    File file = new File(filename);
    
    if (file.exists()) {
        return file;
    }

    List<String> searchPaths = buildSearchPaths();
    
    for (String path : searchPaths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file;
        }
    }
    
    return file;
}

private static List<String> buildSearchPaths() {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        String separator = getOsSeparator();
        for (String path : aiddlPathStr.split(separator)) {
            paths.add(path);
        }
    }
    
    return paths;
}

private static String getOsSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static Term processFile(File file, String filename, Container db, FunctionRegistry freg) throws ParseException, FileNotFoundException {
    parsedFiles.add(filename);
    
    if (verbose) {
        System.out.println("Parsing: " + filename);
    }

    String content = readFileContent(file);
    String prevFolder = currentFolder;
    currentFolder = file.getParent();

    try {
        InputStream inStream = new ByteArrayInputStream(content.getBytes());
        AIDDLParser aiddlParser = new AIDDLParser(inStream);
        
        Term moduleName = aiddlParser.DomainDefinition(db, freg);
        
        Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
        Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
        Parser.pathModuleMap.put(filename, moduleName);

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

private static void printParsedFiles() {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
}

private static void handleParseException(String filename, ParseException e) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleFileNotFoundException(FileNotFoundException e) {
    e.printStackTrace();
    System.exit(1);
}