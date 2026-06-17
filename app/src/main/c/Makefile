# Copyright (c) 2026 NandShift. All Rights Reserved.
# 
#  This file is part of Silencer Core.
#  This source code is made available for personal security auditing purposes only.
#  It may not be copied, modified, compiled, redistributed, or used to create 
#  derivative works without explicit written permission.

CC = cl.exe
LINKER = link.exe
 
# Project root relative to src/main/c
ROOTDIR = ..\..\..

# Define directories
OUTDIR = $(ROOTDIR)\bin\main\c
INCDIR = headers
DLLOUTDIR = $(ROOTDIR)
CTEST_SRCDIR = $(ROOTDIR)\src\test\c
 
CFLAGS = /nologo /utf-8 /O2 /MD /LD /W3 /I$(INCDIR) /Fo$(OUTDIR)\ 
CFLAGS_DEBUG = /nologo /utf-8 /Od /Zi /MD /LD /W3 /I$(INCDIR) /Fo$(OUTDIR)\ 

LIBS = ntdll.lib advapi32.lib ole32.lib oleaut32.lib taskschd.lib
TARGET = sp_native.dll
IMPLIBNAME = sp_native.lib
SRC = *.c
 
all: $(TARGET)

# Use CFLAGS_DEBUG and add /DEBUG to the linker flags for debug builds
$(TARGET): $(SRC)
    @if not exist $(OUTDIR) mkdir $(OUTDIR)
    $(CC) $(CFLAGS) $(SRC) /link $(LIBS) /RELEASE /OPT:REF /OPT:ICF /machine:x64 /OUT:$(DLLOUTDIR)\$(TARGET) /IMPLIB:$(OUTDIR)\$(IMPLIBNAME) 
	copy $(DLLOUTDIR)\$(TARGET) $(CTEST_SRCDIR)\ 

clean:
    @if exist $(OUTDIR) rmdir /S /Q $(OUTDIR)
    @if exist $(DLLOUTDIR)\$(TARGET) del $(DLLOUTDIR)\$(TARGET)
    @if exist $(CTEST_SRCDIR)\$(TARGET) del $(CTEST_SRCDIR)\$(TARGET)
	
