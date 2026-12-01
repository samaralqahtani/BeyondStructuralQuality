public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	try {
		ResolvedFile resolvedFile = resolveFile(filename);
		return parseResolvedFile(resolvedFile, db, freg);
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

private static ResolvedFile resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);
	if (file.exists()) {
		return new ResolvedFile(filename, file);
	}

	for (String path : getSearchPaths()) {
		String resolvedFilename = path + "/" + filename;
		File candidate = new File(resolvedFilename);

		if (candidate.exists()) {
			return new ResolvedFile(resolvedFilename, candidate);
		}
	}

	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}

	throw new FileNotFoundException(
			"Could not find " + filename + " locally or in AIDDL_PATH ("
					+ System.getenv("AIDDL_PATH") + ")");
}

private static List<String> getSearchPaths() {
	List<String> paths = new ArrayList<>();
	paths.add(currentFolder);

	String aiddlPath = System.getenv("AIDDL_PATH");
	if (aiddlPath != null) {
		for (String path : aiddlPath.split(File.pathSeparator)) {
			paths.add(path);
		}
	}

	return paths;
}

private static Term parseResolvedFile(
		ResolvedFile resolvedFile,
		Container db,
		FunctionRegistry freg) throws FileNotFoundException, ParseException {

	String filename = resolvedFile.filename;
	File file = resolvedFile.file;

	parsedFiles.add(filename);
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}

	String content = readFile(file);
	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		InputStream input = new ByteArrayInputStream(content.getBytes());
		AIDDLParser parser = new AIDDLParser(input);
		Term moduleName = parser.DomainDefinition(db, freg);

		registerModule(moduleName, filename, file);

		if (open) {
			throw new ParseException("Unclosed expression in: " + file);
		}

		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static void registerModule(Term moduleName, String filename, File file) {
	File absoluteFile = file.getAbsoluteFile();

	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getPath());
	pathModuleMap.put(filename, moduleName);
}

private static final class ResolvedFile {
	private final String filename;
	private final File file;

	private ResolvedFile(String filename, File file) {
		this.filename = filename;
		this.file = file;
	}
}