public void printElementDecl(PrintWriter out, Project project,
                             String name, Class element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper helper = getIntrospectionHelper(project, element);
    if (helper == null) {
        return;
    }

    if (Reference.class.equals(element)) {
        printReferenceDecl(out, name);
        return;
    }

    Vector nestedElements = getNestedElements(helper, element);
    printContentDecl(out, name, nestedElements);
    printAttributeDecl(out, name, helper);
    printNestedElementDecls(out, project, helper, nestedElements);
}

private IntrospectionHelper getIntrospectionHelper(Project project,
                                                   Class element) {
    try {
        return IntrospectionHelper.getHelper(project, element);
    } catch (Throwable failure) {
        return null;
    }
}

private void printReferenceDecl(PrintWriter out, String name) {
    StringBuffer declaration = new StringBuffer("<!ELEMENT ");
    declaration.append(name).append(" EMPTY>").append(LINE_SEP);
    declaration.append("<!ATTLIST ").append(name);
    declaration.append(LINE_SEP).append("          id ID #IMPLIED");
    declaration.append(LINE_SEP).append("          refid IDREF #IMPLIED");
    declaration.append(">").append(LINE_SEP);
    out.println(declaration);
}

private Vector getNestedElements(IntrospectionHelper helper, Class element) {
    Vector elements = new Vector();

    if (helper.supportsCharacters()) {
        elements.addElement("#PCDATA");
    }
    if (TaskContainer.class.isAssignableFrom(element)) {
        elements.addElement(TASKS);
    }

    Enumeration nested = helper.getNestedElements();
    while (nested.hasMoreElements()) {
        elements.addElement(nested.nextElement());
    }
    return elements;
}

private void printContentDecl(PrintWriter out, String name, Vector elements) {
    StringBuffer declaration = new StringBuffer("<!ELEMENT ");
    declaration.append(name).append(" ");

    if (elements.isEmpty()) {
        declaration.append("EMPTY");
    } else {
        appendContentModel(declaration, elements);
    }

    declaration.append(">");
    out.println(declaration);
}

private void appendContentModel(StringBuffer declaration, Vector elements) {
    declaration.append("(");
    appendAlternatives(declaration, elements);
    declaration.append(")");

    if (elements.size() > 1
        || !"#PCDATA".equals(elements.elementAt(0))) {
        declaration.append("*");
    }
}

private void appendAlternatives(StringBuffer declaration, Vector values) {
    for (int i = 0; i < values.size(); i++) {
        if (i > 0) {
            declaration.append(" | ");
        }
        declaration.append(values.elementAt(i));
    }
}

private void printAttributeDecl(PrintWriter out, String name,
                                IntrospectionHelper helper) {
    StringBuffer declaration = new StringBuffer("<!ATTLIST ");
    declaration.append(name);
    declaration.append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration attributes = helper.getAttributes();
    while (attributes.hasMoreElements()) {
        String attributeName = (String) attributes.nextElement();
        if (!"id".equals(attributeName)) {
            appendAttributeDecl(declaration, attributeName,
                                helper.getAttributeType(attributeName));
        }
    }

    declaration.append(">").append(LINE_SEP);
    out.println(declaration);
}

private void appendAttributeDecl(StringBuffer declaration,
                                 String name, Class type) {
    declaration.append(LINE_SEP).append("          ");
    declaration.append(name).append(" ");
    appendAttributeType(declaration, type);
    declaration.append("#IMPLIED");
}

private void appendAttributeType(StringBuffer declaration, Class type) {
    if (Boolean.class.equals(type) || Boolean.TYPE.equals(type)) {
        declaration.append(BOOLEAN).append(" ");
    } else if (Reference.class.isAssignableFrom(type)) {
        declaration.append("IDREF ");
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        appendEnumeratedAttributeType(declaration, type);
    } else if (isEnumType(type)) {
        appendEnumType(declaration, type);
    } else {
        appendCdataType(declaration);
    }
}

private void appendEnumeratedAttributeType(StringBuffer declaration,
                                           Class type) {
    try {
        EnumeratedAttribute attribute =
            (EnumeratedAttribute) type.newInstance();
        String[] values = attribute.getValues();

        if (values == null || values.length == 0 || !areNmtokens(values)) {
            appendCdataType(declaration);
        } else {
            appendChoices(declaration, values);
        }
    } catch (InstantiationException failure) {
        appendCdataType(declaration);
    } catch (IllegalAccessException failure) {
        appendCdataType(declaration);
    }
}

private boolean isEnumType(Class type) {
    Class superClass = type.getSuperclass();
    return superClass != null
        && "java.lang.Enum".equals(superClass.getName());
}

private void appendEnumType(StringBuffer declaration, Class type) {
    try {
        Object[] values = (Object[]) type.getMethod(
            "values", (Class[]) null).invoke(null, (Object[]) null);

        if (values.length == 0) {
            appendCdataType(declaration);
            return;
        }

        declaration.append("(");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                declaration.append(" | ");
            }
            declaration.append(type.getMethod("name", (Class[]) null)
                .invoke(values[i], (Object[]) null));
        }
        declaration.append(") ");
    } catch (Exception failure) {
        appendCdataType(declaration);
    }
}

private void appendChoices(StringBuffer declaration, String[] values) {
    declaration.append("(");
    for (int i = 0; i < values.length; i++) {
        if (i > 0) {
            declaration.append(" | ");
        }
        declaration.append(values[i]);
    }
    declaration.append(") ");
}

private void appendCdataType(StringBuffer declaration) {
    declaration.append("CDATA ");
}

private void printNestedElementDecls(PrintWriter out, Project project,
                                     IntrospectionHelper helper,
                                     Vector nestedElements) {
    for (int i = 0; i < nestedElements.size(); i++) {
        String nestedName = (String) nestedElements.elementAt(i);
        if (isDeclaredNestedElement(nestedName)) {
            printElementDecl(out, project, nestedName,
                             helper.getElementType(nestedName));
        }
    }
}

private boolean isDeclaredNestedElement(String name) {
    return !"#PCDATA".equals(name)
        && !TASKS.equals(name)
        && !TYPES.equals(name);
}