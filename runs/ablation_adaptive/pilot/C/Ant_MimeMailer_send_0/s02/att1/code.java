public void send() {
    try {
        Session session = createMailSession();
        MimeMessage msg = createMimeMessage(session);
        addAttachmentsToMessage(msg);
        sendMessage(session, msg);
    } catch (MessagingException | IOException e) {
        throw new BuildException(GENERIC_ERROR, e);
    }
}

private Session createMailSession() throws BuildException {
    Properties props = new Properties();
    props.put("mail.smtp.host", host);
    props.put("mail.smtp.port", String.valueOf(port));

    if (SSL) {
        addSSLProvider();
        props.put("mail.smtp.socketFactory.class", SSL_FACTORY);
        props.put("mail.smtp.socketFactory.fallback", "false");
        if (isPortExplicitlySpecified()) {
            props.put("mail.smtp.socketFactory.port", String.valueOf(port));
        }
    }

    Authenticator auth = null;
    if (user != null || password != null) {
        props.put("mail.smtp.auth", "true");
        auth = new SimpleAuthenticator(user, password);
    }

    if (isStartTLSEnabled()) {
        props.put("mail.smtp.starttls.enable", "true");
    }

    return Session.getInstance(props, auth);
}

private void addSSLProvider() throws BuildException {
    try {
        Provider p = (Provider) Class.forName("com.sun.net.ssl.internal.ssl.Provider").newInstance();
        Security.addProvider(p);
    } catch (Exception e) {
        throw new BuildException("could not instantiate ssl security provider, check that you have JSSE in your classpath");
    }
}

private MimeMessage createMimeMessage(Session session) throws MessagingException, UnsupportedEncodingException {
    MimeMessage msg = new MimeMessage(session);

    if (from.getName() == null) {
        msg.setFrom(new InternetAddress(from.getAddress()));
    } else {
        msg.setFrom(new InternetAddress(from.getAddress(), from.getName()));
    }

    msg.setReplyTo(internetAddresses(replyToList));
    msg.setRecipients(Message.RecipientType.TO, internetAddresses(toList));
    msg.setRecipients(Message.RecipientType.CC, internetAddresses(ccList));
    msg.setRecipients(Message.RecipientType.BCC, internetAddresses(bccList));

    String charset = getCharset();
    StringDataSource sds = new StringDataSource();
    sds.setContentType(message.getMimeType());
    sds.setCharset(charset);

    if (subject != null) {
        msg.setSubject(subject, charset);
    }

    msg.addHeader("Date", getDate());

    if (headers != null) {
        for (Iterator iter = headers.iterator(); iter.hasNext();) {
            Header h = (Header) iter.next();
            msg.addHeader(h.getName(), h.getValue());
        }
    }

    PrintStream out = new PrintStream(sds.getOutputStream());
    message.print(out);
    out.close();

    MimeBodyPart textbody = new MimeBodyPart();
    textbody.setDataHandler(new DataHandler(sds));
    attachments.addBodyPart(textbody);

    return msg;
}

private String getCharset() {
    String charset = parseCharSetFromMimeType(message.getMimeType());
    if (charset != null) {
        message.setCharset(charset);
    } else {
        charset = message.getCharset();
        if (charset == null) {
            charset = DEFAULT_CHARSET;
            message.setCharset(charset);
        }
    }
    return charset;
}

private void addAttachmentsToMessage(MimeMessage msg) throws MessagingException {
    MimeMultipart attachments = new MimeMultipart();
    Enumeration e = files.elements();
    while (e.hasMoreElements()) {
        File file = (File) e.nextElement();
        MimeBodyPart body = new MimeBodyPart();
        if (!file.exists() || !file.canRead()) {
            throw new BuildException("File \"" + file.getAbsolutePath() + "\" does not exist or is not readable.");
        }
        FileDataSource fileData = new FileDataSource(file);
        DataHandler fileDataHandler = new DataHandler(fileData);
        body.setDataHandler(fileDataHandler);
        body.setFileName(file.getName());
        attachments.addBodyPart(body);
    }
    msg.setContent(attachments);
}

private void sendMessage(Session session, MimeMessage msg) throws MessagingException {
    try {
        Transport transport = session.getTransport(SSL ? "smtps" : "smtp");
        transport.connect(host, user, password);
        transport.sendMessage(msg, msg.getAllRecipients());
    } catch (SendFailedException sfe) {
        handleSendFailedException(sfe);
    }
}

private void handleSendFailedException(SendFailedException sfe) throws BuildException {
    if (!shouldIgnoreInvalidRecipients()) {
        throw new BuildException(GENERIC_ERROR, sfe);
    } else if (sfe.getValidSentAddresses() == null || sfe.getValidSentAddresses().length == 0) {
        throw new BuildException("Couldn't reach any recipient", sfe);
    } else {
        handleInvalidAddresses(sfe);
    }
}

private void handleInvalidAddresses(SendFailedException sfe) {
    Address[] invalid = sfe.getInvalidAddresses();
    if (invalid == null) {
        invalid = new Address[0];
    }
    for (int i = 0; i < invalid.length; i++) {
        didntReach(invalid[i], "invalid", sfe);
    }
    Address[] validUnsent = sfe.getValidUnsentAddresses();
    if (validUnsent == null) {
        validUnsent = new Address[0];
    }
    for (int i = 0; i < validUnsent.length; i++) {
        didntReach(validUnsent[i], "valid", sfe);
    }
}