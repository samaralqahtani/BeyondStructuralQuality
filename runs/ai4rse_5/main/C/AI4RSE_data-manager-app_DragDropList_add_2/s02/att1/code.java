public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateInsertionIndex(index);

  if (isAlreadyAtIndex(index, item)) {
    return;
  }

  DragDropItem<T> constructedItem = new DragDropItem<>(item);
  insert(index, constructedItem);
  updateDraggable();
  registerDropListeners(constructedItem);
  registerDragListeners(constructedItem);
}

private void validateInsertionIndex(int index) {
  if (index < 0 || index > items.size()) {
    throw new IndexOutOfBoundsException("Index out of bounds");
  }
}

private boolean isAlreadyAtIndex(int index, T item) {
  return index > 0 && index < items.size() && getAt(index) == item;
}

private void insert(int index, DragDropItem<T> constructedItem) {
  if (index == 0) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
    return;
  }

  if (index == items.size()) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
    return;
  }

  DragDropItem<T> currentItem = items.get(index);
  int componentIndex = getContent().indexOf(currentItem);
  items.add(index, constructedItem);
  getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void registerDropListeners(DragDropItem<T> item) {
  item.addDropBeforeListener(event ->
      event.getDragSourceComponent().ifPresent(
          source -> handleDrop(source, event.getComponent(), 0)));

  item.addDropAfterListener(event ->
      event.getDragSourceComponent().ifPresent(
          source -> handleDrop(source, event.getComponent(), 1)));
}

private void handleDrop(Object source, Object target, int positionOffset) {
  if (!(source instanceof DragDropItem<?> sourceItem)
      || !(target instanceof DragDropItem<?> targetItem)
      || !hasExpectedItemType(sourceItem)
      || !hasExpectedItemType(targetItem)) {
    return;
  }

  int dropPosition = items.indexOf(targetItem) + positionOffset;
  move(dropPosition, castItem(sourceItem));
}

private boolean hasExpectedItemType(DragDropItem<?> item) {
  return itemClazz.equals(item.getItem().getClass());
}

@SuppressWarnings("unchecked")
private DragDropItem<T> castItem(DragDropItem<?> item) {
  return (DragDropItem<T>) item;
}

private void registerDragListeners(DragDropItem<T> item) {
  item.addDragStartListener(event -> handleDragStart(event.getComponent()));
  item.addDragEndListener(event -> handleDragEnd(event.getComponent()));
}

private void handleDragStart(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(true));

  int draggedIndex = items.indexOf(draggedItem);
  disableAdjacentDropTargets(draggedIndex);

  draggedItem.setDropActive(false);
  draggedItem.setClassName(INVISIBLE_CSS, true);
}

private void disableAdjacentDropTargets(int draggedIndex) {
  if (draggedIndex > 0) {
    items.get(draggedIndex - 1).setDropAfterEnabled(false);
  }

  if (draggedIndex < items.size() - 1) {
    items.get(draggedIndex + 1).setDropBeforeEnabled(false);
  }
}

private void handleDragEnd(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(false));
  draggedItem.setClassName(INVISIBLE_CSS, false);
  updateDropTargets();
}