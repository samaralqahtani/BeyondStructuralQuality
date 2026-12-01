public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        File file = locateFile(filename);
        
        if (!file.exists()) {
            handleFileNotFound(filename);
        }

        return processFile(file, db, freg);
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    }
    
    return null;
}

private static File locateFile(String filename) throws FileNotFoundException {
    File file = new File(filename);
    
    if (file.exists()) {
        return file;
    }

    String separator = getOSSeparator();
    List<String> searchPaths = buildSearchPaths(separator);
    
    for (String path : searchPaths) {
        File candidate = new File(path + "/" + filename);
        if (candidate.exists()) {
            return candidate;
        }
    }
    
    return file;
}

private static String getOSSeparator() {
    String osName = System.getProperty("os.name");
    return osName.toLowerCase().contains("win") ? ";" : ":";
}

private static List<String> buildSearchPaths(String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPath = System.getenv("AIDDL_PATH");
    if (aiddlPath != null) {
        Collections.addAll(paths, aiddlPath.split(separator));
    }
    
    return paths;
}

private static void handleFileNotFound(String filename) throws FileNotFoundException {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
    throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
}

private static Term processFile(File file, Container db, FunctionRegistry freg) throws FileNotFoundException, ParseException {
    String absolutePath = file.getAbsolutePath();
    
    // if (parsedFiles.contains(absolutePath)) {
    //     if (verbose) {
    //         System.out.println("Already parsed: " + absolutePath);
    //     }
    //     return pathModuleMap.get(absolutePath);
    // }

    parsedFiles.add(absolutePath);
    if (verbose) {
        System.out.println("Parsing: " + absolutePath);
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
        Parser.pathModuleMap.put(absolutePath, moduleName);
        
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