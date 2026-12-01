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

        parsedFiles.add(filename);
        if (verbose) {
            System.out.println("Parsing: " + filename);
        }

        String content = readFileContent(file);
        String prevFolder = currentFolder;
        currentFolder = file.getParent();

        Term moduleName = parseContent(content, db, freg);
        
        Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
        Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
        Parser.pathModuleMap.put(filename, moduleName);

        if (open) {
            throw new ParseException("Unclosed expression in: " + file);
        }
        currentFolder = prevFolder;

        return moduleName;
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
    List<String> paths = buildSearchPaths(separator);
    
    for (String path : paths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file;
        }
    }
    
    return file;
}

private static String getOSSeparator() {
    String os = System.getProperty("os.name");
    return os.toLowerCase().contains("win") ? ";" : ":";
}

private static List<String> buildSearchPaths(String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static String readFileContent(File file) throws FileNotFoundException {
    Scanner scanner = new Scanner(file);
    scanner.useDelimiter("\\Z");
    String content = scanner.next();
    scanner.close();
    return content;
}

private static Term parseContent(String content, Container db, FunctionRegistry freg) throws ParseException {
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    AIDDLParser aiddlParser = new AIDDLParser(inStream);
    return aiddlParser.DomainDefinition(db, freg);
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