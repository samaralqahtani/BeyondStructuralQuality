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
    } catch (Throwable t) {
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
    Vector nestedElements = new Vector();

    if (helper.supportsCharacters()) {
        nestedElements.addElement("#PCDATA");
    }
    if (TaskContainer.class.isAssignableFrom(element)) {
        nestedElements.addElement(TASKS);
    }

    Enumeration elements = helper.getNestedElements();
    while (elements.hasMoreElements()) {
        nestedElements.addElement(elements.nextElement());
    }

    return nestedElements;
}

private void printContentDecl(PrintWriter out, String name,
                              Vector nestedElements) {
    StringBuffer declaration = new StringBuffer("<!ELEMENT ");
    declaration.append(name).append(" ");

    if (nestedElements.isEmpty()) {
        declaration.append("EMPTY");
    } else {
        appendChoice(declaration, nestedElements);
        if (requiresRepetition(nestedElements)) {
            declaration.append("*");
        }
    }

    declaration.append(">");
    out.println(declaration);
}

private boolean requiresRepetition(Vector nestedElements) {
    return nestedElements.size() > 1
        || !"#PCDATA".equals(nestedElements.elementAt(0));
}

private void appendChoice(StringBuffer declaration, Vector values) {
    declaration.append("(");
    for (int i = 0; i < values.size(); i++) {
        appendChoiceSeparator(declaration, i);
        declaration.append(values.elementAt(i));
    }
    declaration.append(")");
}

private void appendChoice(StringBuffer declaration, String[] values) {
    declaration.append("(");
    for (int i = 0; i < values.length; i++) {
        appendChoiceSeparator(declaration, i);
        declaration.append(values[i]);
    }
    declaration.append(")");
}

private void appendChoiceSeparator(StringBuffer declaration, int index) {
    if (index > 0) {
        declaration.append(" | ");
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
            appendAttributeDecl(declaration, attributeName, helper);
        }
    }

    declaration.append(">").append(LINE_SEP);
    out.println(declaration);
}

private void appendAttributeDecl(StringBuffer declaration,
                                 String attributeName,
                                 IntrospectionHelper helper) {
    declaration.append(LINE_SEP).append("          ");
    declaration.append(attributeName).append(" ");

    Class type = helper.getAttributeType(attributeName);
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
    } else if (isJavaEnum(type)) {
        appendJavaEnumType(declaration, type);
    } else {
        declaration.append("CDATA ");
    }
}

private void appendEnumeratedAttributeType(StringBuffer declaration,
                                           Class type) {
    try {
        EnumeratedAttribute attribute =
            (EnumeratedAttribute) type.newInstance();
        String[] values = attribute.getValues();

        if (values == null || values.length == 0 || !areNmtokens(values)) {
            declaration.append("CDATA ");
        } else {
            appendChoice(declaration, values);
            declaration.append(" ");
        }
    } catch (InstantiationException e) {
        declaration.append("CDATA ");
    } catch (IllegalAccessException e) {
        declaration.append("CDATA ");
    }
}

private boolean isJavaEnum(Class type) {
    Class superclass = type.getSuperclass();
    return superclass != null
        && "java.lang.Enum".equals(superclass.getName());
}

private void appendJavaEnumType(StringBuffer declaration, Class type) {
    try {
        Object[] values = (Object[]) type.getMethod(
            "values", (Class[]) null).invoke(null, (Object[]) null);

        if (values.length == 0) {
            declaration.append("CDATA ");
            return;
        }

        declaration.append("(");
        for (int i = 0; i < values.length; i++) {
            appendChoiceSeparator(declaration, i);
            declaration.append(type.getMethod("name", (Class[]) null)
                .invoke(values[i], (Object[]) null));
        }
        declaration.append(") ");
    } catch (Exception e) {
        declaration.append("CDATA ");
    }
}

private void printNestedElementDecls(PrintWriter out, Project project,
                                     IntrospectionHelper helper,
                                     Vector nestedElements) {
    for (int i = 0; i < nestedElements.size(); i++) {
        String nestedName = (String) nestedElements.elementAt(i);
        if (isConcreteNestedElement(nestedName)) {
            printElementDecl(out, project, nestedName,
                             helper.getElementType(nestedName));
        }
    }
}

private boolean isConcreteNestedElement(String name) {
    return !"#PCDATA".equals(name)
        && !TASKS.equals(name)
        && !TYPES.equals(name);
}