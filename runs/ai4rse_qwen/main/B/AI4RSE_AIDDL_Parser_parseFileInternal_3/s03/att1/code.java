public static Term parseFileInternal( String filename, Container db, FunctionRegistry freg  )  {
		if ( moduleFileMap.isEmpty() ) {
			loadAiddlPath();
		}
		
		try {
			File file = locateFile(filename);
			
			if ( !file.exists() ) {
				printParsedFiles();
				throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
			}
			
			return processFile(file, db, freg);
		} catch (ParseException e) {
			handleParseException(e, filename);
		} catch (FileNotFoundException e) {
			handleFileNotFoundException(e);
		}  
		return null;
	}
	
	private static File locateFile(String filename) {
		String OS = System.getProperty("os.name");
		String sep = OS.toLowerCase().contains("win") ? ";" : ":";
		
		File file = new File(filename);
		
		if (!file.exists()) {
			List<String> paths = buildSearchPaths(sep);
			for (String path : paths) {
				file = new File(path + "/" + filename);
				if (file.exists()) {
					break;
				}
			}
		}
		return file;
	}
	
	private static List<String> buildSearchPaths(String sep) {
		List<String> paths = new ArrayList<>();
		paths.add(currentFolder);
		String aiddlPathStr = System.getenv("AIDDL_PATH");
		if (aiddlPathStr != null) {
			Collections.addAll(paths, aiddlPathStr.split(sep));
		}
		return paths;
	}
	
	private static void printParsedFiles() {
		for (String fname : parsedFiles) {
			System.err.println(fname);
		}
	}
	
	private static Term processFile(File file, Container db, FunctionRegistry freg) throws ParseException, FileNotFoundException {
		String filename = file.getAbsolutePath();
		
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
	
	private static void handleParseException(ParseException e, String filename) {
		System.err.println("In file " + filename);
		e.printStackTrace();
		System.exit(1);
	}
	
	private static void handleFileNotFoundException(FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}