public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	try {
		File file = resolveFile(filename);
		filename = file.getPath();

		parsedFiles.add(filename);
		logParsing(filename);

		String content = readFile(file);
		return parseContent(filename, file, content, db, freg);
	} catch (ParseException e) {
		System.err.println("In file " + filename);
		e.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}

	return null;
}

private static File resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);
	if (file.exists()) {
		return file;
	}

	String aiddlPath = System.getenv("AIDDL_PATH");
	for (String path : getSearchPaths(aiddlPath)) {
		file = new File(path + "/" + filename);
		if (file.exists()) {
			return file;
		}
	}

	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}

	throw new FileNotFoundException(
			"Could not find " + filename
					+ " locally or in AIDDL_PATH (" + aiddlPath + ")");
}

private static List<String> getSearchPaths(String aiddlPath) {
	List<String> paths = new ArrayList<>();
	paths.add(currentFolder);

	if (aiddlPath != null) {
		String separator = System.getProperty("os.name")
				.toLowerCase()
				.contains("win") ? ";" : ":";

		Collections.addAll(paths, aiddlPath.split(separator));
	}

	return paths;
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static Term parseContent(
		String filename,
		File file,
		String content,
		Container db,
		FunctionRegistry freg) throws ParseException {

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		InputStream input = new ByteArrayInputStream(content.getBytes());
		AIDDLParser parser = new AIDDLParser(input);
		Term moduleName = parser.DomainDefinition(db, freg);

		registerModule(filename, file, moduleName);

		if (open) {
			throw new ParseException("Unclosed expression in: " + file);
		}

		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static void registerModule(String filename, File file, Term moduleName) {
	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getPath());
	pathModuleMap.put(filename, moduleName);
}