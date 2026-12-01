public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateIndex(index);

  if (isDuplicateAt(index, item)) {
    return;
  }

  DragDropItem<T> constructedItem = new DragDropItem<>(item);
  insertItem(index, constructedItem);
  updateDraggable();
  registerDropListeners(constructedItem);
  registerDragListeners(constructedItem);
}

private void validateIndex(int index) {
  if (index < 0 || index > items.size()) {
    throw new IndexOutOfBoundsException("Index out of bounds");
  }
}

private boolean isDuplicateAt(int index, T item) {
  return index > 0 && index < items.size() && getAt(index) == item;
}

private void insertItem(int index, DragDropItem<T> constructedItem) {
  if (index == 0) {
    insertFirst(constructedItem);
  } else if (index == items.size()) {
    insertLast(constructedItem);
  } else {
    insertAt(index, constructedItem);
  }
}

private void insertFirst(DragDropItem<T> constructedItem) {
  items.addFirst(constructedItem);
  getContent().addComponentAsFirst(constructedItem);
}

private void insertLast(DragDropItem<T> constructedItem) {
  items.add(constructedItem);
  getContent().add(constructedItem);
  constructedItem.setDropAfterEnabled(true);
}

private void insertAt(int index, DragDropItem<T> constructedItem) {
  DragDropItem<T> currentItem = items.get(index);
  int componentIndex = getContent().indexOf(currentItem);

  items.add(index, constructedItem);
  getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void registerDropListeners(DragDropItem<T> constructedItem) {
  constructedItem.addDropBeforeListener(dropEvent ->
      dropEvent.getDragSourceComponent().ifPresent(source ->
          handleDrop(source, dropEvent.getComponent(), 0)));

  constructedItem.addDropAfterListener(dropEvent ->
      dropEvent.getDragSourceComponent().ifPresent(source ->
          handleDrop(source, dropEvent.getComponent(), 1)));
}

private void handleDrop(Object source, Object target, int positionOffset) {
  if (!(source instanceof DragDropList.DragDropItem<?> sourceItem)
      || !(target instanceof DragDropList.DragDropItem<?> targetItem)
      || !hasSupportedType(sourceItem)
      || !hasSupportedType(targetItem)) {
    return;
  }

  int dropPosition = items.indexOf(targetItem) + positionOffset;
  move(dropPosition, castItem(sourceItem));
}

private boolean hasSupportedType(DragDropList.DragDropItem<?> dragDropItem) {
  return itemClazz.equals(dragDropItem.getItem().getClass());
}

@SuppressWarnings("unchecked")
private DragDropItem<T> castItem(DragDropList.DragDropItem<?> dragDropItem) {
  return (DragDropItem<T>) dragDropItem;
}

private void registerDragListeners(DragDropItem<T> constructedItem) {
  constructedItem.addDragStartListener(event -> handleDragStart(event.getComponent()));
  constructedItem.addDragEndListener(event -> handleDragEnd(event.getComponent()));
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