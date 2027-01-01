JAVAC = javac
JAVA = java
RELEASE = 17
LINT_FLAGS = --release $(RELEASE) -Xlint:all -Werror

MAIN_OUT = out/main
TEST_OUT = out/test

SRC_FILES = $(shell find src -name "*.java")
TEST_FILES = $(shell find tests -name "*.java")

.PHONY: all build test run run-memory clean

all: build test

build:
	@mkdir -p $(MAIN_OUT)
	$(JAVAC) $(LINT_FLAGS) -d $(MAIN_OUT) $(SRC_FILES)

test: build
	@mkdir -p $(TEST_OUT)
	$(JAVAC) $(LINT_FLAGS) -cp $(MAIN_OUT) -d $(TEST_OUT) $(TEST_FILES)
	$(JAVA) -cp $(MAIN_OUT):$(TEST_OUT) com.sms.TestRunner

run: build
	$(JAVA) -cp $(MAIN_OUT) com.sms.Main

run-memory: build
	$(JAVA) -cp $(MAIN_OUT) com.sms.Main --in-memory

clean:
	rm -rf out data/students.csv
