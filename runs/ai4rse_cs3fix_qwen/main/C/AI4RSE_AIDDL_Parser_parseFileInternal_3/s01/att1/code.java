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

    String aiddlPathStr = System.getenv("AIDDL_PATH");
    String separator = getOSSeparator();
    
    List<String> paths = buildSearchPaths(aiddlPathStr, separator);
    
    for (String path : paths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return path + "/" + filename;
        }
    }
    
    return null;
}

private static String getOSSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static List<String> buildSearchPaths(String aiddlPathStr, String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    if (aiddlPathStr != null) {
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static Term processFile(String filePath, Container db, FunctionRegistry freg) throws FileNotFoundException, ParseException {
    parsedFiles.add(filePath);
    if (verbose) {
        System.out.println("Parsing: " + filePath);
    }

    File file = new File(filePath);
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
    Parser.pathModuleMap.put(file.getAbsolutePath(), moduleName);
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