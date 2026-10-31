/**
 * Copyright (c) 2026 NandShift. All Rights Reserved.
 * 
 *  This file is part of Silencer Core.
 *  This source code is made available for personal security auditing purposes only.
 *  It may not be copied, modified, compiled, redistributed, or used to create 
 *  derivative works without explicit written permission.
 */

package com.nandshift.silencercore.nativeapi.win32;

import java.util.HashMap;
import java.util.Map;

/**
 * Constants for Win32 API
 */
public final class Win32Const {
    private Win32Const() {
    }

    public static final int C_BOOL_FALSE = 0;
    public static final int C_BOOL_TRUE = 1;

    // winerror.h
    public static final int ERROR_SUCCESS = 0; // LSTATUS
    public static final int ERROR_FILE_NOT_FOUND = 2;
    public static final int ERROR_INVALID_PARAMETER = 87;
    public static final int ERROR_INVALID_HANDLE = 6;
    public static final int ERROR_ACCESS_DENIED = 5;
    public static final int ERROR_ALREADY_EXISTS = 183;

    public static final int NT_STATUS_SUCCESS = 0;
    public static final int HRESULT_S_OK = 0;

    public static final int MAX_SID_SIZE = 68;

    public static final int FORMAT_MESSAGE_FROM_SYSTEM = 0x00001000;
    public static final int FORMAT_MESSAGE_IGNORE_INSERTS = 0x00000200;

    // combaseapi.h
    public static final int COINIT_MULTITHREADED = 0x0;
    // objbase.h 
    public static final int COINIT_APARTMENTTHREADED = 0x2;

    public enum RegistryKey {
        // main predefined root keys
        HKEY_CLASSES_ROOT(0x80000000L),
        HKEY_CURRENT_USER(0x80000001L),
        HKEY_LOCAL_MACHINE(0x80000002L),
        HKEY_USERS(0x80000003L),
        HKEY_PERFORMANCE_DATA(0x80000004L),
        HKEY_CURRENT_CONFIG(0x80000005L),
        HKEY_DYN_DATA(0x80000006L),

        ;

        private final long value;

        RegistryKey(long value) {
            this.value = value;
        }

        public long getValue() {
            return value;
        }

    }

    public enum RegGetValueFlags {
        RRF_RT_ANY(0x0000ffff),
        RRF_RT_DWORD(0x00000018),
        RRF_RT_QWORD(0x00000048),
        RRF_RT_REG_BINARY(0x00000008),
        RRF_RT_REG_DWORD(0x00000010),
        RRF_RT_REG_EXPAND_SZ(0x00000004),
        RRF_RT_REG_MULTI_SZ(0x00000020),
        RRF_RT_REG_NONE(0x00000001),
        RRF_RT_REG_QWORD(0x00000040),
        RRF_RT_REG_SZ(0x00000002),
        ;

        private final int value;

        RegGetValueFlags(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    // winnt.h
    public enum RegistryValueType {
        REG_NONE(0),
        REG_SZ(1),
        REG_EXPAND_SZ(2),
        REG_BINARY(3),
        REG_DWORD(4),
        REG_DWORD_LITTLE_ENDIAN(4),
        REG_DWORD_BIG_ENDIAN(5),
        REG_LINK(6),
        REG_MULTI_SZ(7),
        REG_RESOURCE_LIST(8),
        REG_FULL_RESOURCE_DESCRIPTOR(9),
        REG_RESOURCE_REQUIREMENTS_LIST(10),
        REG_QWORD(11),
        REG_QWORD_LITTLE_ENDIAN(11),
        ;

        private final int value;

        RegistryValueType(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum ProcessAccess {
        PROCESS_ALL_ACCESS(0x001F0FFF),
        PROCESS_CREATE_PROCESS(0x0080),
        PROCESS_CREATE_THREAD(0x0002),
        PROCESS_DUP_HANDLE(0x0040),
        PROCESS_QUERY_INFORMATION(0x0400),
        PROCESS_QUERY_LIMITED_INFORMATION(0x1000),
        PROCESS_SET_INFORMATION(0x0200),
        PROCESS_SET_QUOTA(0x0100),
        PROCESS_SUSPEND_RESUME(0x0800),
        PROCESS_TERMINATE(0x0001),
        PROCESS_VM_OPERATION(0x0008),
        PROCESS_VM_READ(0x0010),
        PROCESS_VM_WRITE(0x0020),
        SYNCHRONIZE(0x00100000L),

        ;

        private final long value;

        ProcessAccess(long value) {
            this.value = value;
        }

        public int getValue() {
            return (int) value;
        }
    }

    public enum ProcessInformationClass {
        PROCESS_BASIC_INFORMATION(0),
        PROCESS_QUOTA_LIMITS(1),
        PROCESS_IO_COUNTERS(2),
        PROCESS_VM_COUNTERS(3),
        PROCESS_TIMES(4),
        PROCESS_BASE_PRIORITY(5),
        PROCESS_RAISE_PRIORITY(6),
        PROCESS_DEBUG_PORT(7),
        PROCESS_EXCEPTION_PORT(8),
        PROCESS_ACCESS_TOKEN(9),
        PROCESS_LDT_INFORMATION(10),
        PROCESS_LDT_SIZE(11),
        PROCESS_DEFAULT_HARD_ERROR_MODE(12),
        PROCESS_IO_PORT_HANDLERS(13),
        PROCESS_POOLED_USAGE_AND_LIMITS(14),
        PROCESS_WORKING_SET_WATCH(15),
        PROCESS_USER_MODE_IOPL(16),
        PROCESS_ENABLE_ALIGNMENT_FAULT_FIXUP(17),
        PROCESS_PRIORITY_CLASS(18),
        PROCESS_WX86_INFORMATION(19),
        PROCESS_HANDLE_COUNT(20),
        PROCESS_AFFINITY_MASK(21),
        PROCESS_PRIORITY_BOOST(22),
        PROCESS_DEVICE_MAP(23),
        PROCESS_SESSION_INFORMATION(24),
        PROCESS_FOREGROUND_INFORMATION(25),
        PROCESS_WOW64_INFORMATION(26),
        PROCESS_IMAGE_FILE_NAME(27),
        PROCESS_LUID_DEVICE_MAPS_ENABLED(28),
        PROCESS_BREAK_ON_TERMINATION(29),
        PROCESS_DEBUG_OBJECT_HANDLE(30),
        PROCESS_DEBUG_FLAGS(31),
        PROCESS_HANDLE_TRACING(32),
        PROCESS_IO_PRIORITY(33),
        PROCESS_EXECUTE_FLAGS(34),
        PROCESS_TLS_INFORMATION(35),
        PROCESS_COOKIE(36),
        PROCESS_IMAGE_INFORMATION(37),
        PROCESS_CYCLE_TIME(38),
        PROCESS_PAGE_PRIORITY(39),
        PROCESS_INSTRUMENTATION_CALLBACK(40),
        PROCESS_THREAD_STACK_ALLOCATION(41),
        PROCESS_WORKING_SET_WATCH_EX(42),
        PROCESS_IMAGE_FILE_NAME_WIN32(43),
        PROCESS_TELEMETRY_ID_INFORMATION(64),
        PROCESS_SUBSYSTEM_INFORMATION(75),

        ;

        private final int value;

        ProcessInformationClass(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum CreateToolHelp32SnapshotFlags {
        TH32CS_INHERIT(0x00000000),
        TH32CS_SNAPHEAPLIST(0x00000001),
        TH32CS_SNAPPROCESS(0x00000002),
        TH32CS_SNAPTHREAD(0x00000004),
        TH32CS_SNAPMODULE(0x00000008),
        TH32CS_SNAPMODULE32(0x00000010),
        TH32CS_SNAPALL(0x0000000F),

        ;

        private final int value;

        CreateToolHelp32SnapshotFlags(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum RegistryKeyAccess {
        KEY_ALL_ACCESS(0xF003F),
        KEY_CREATE_LINK(0x0020),
        KEY_CREATE_SUB_KEY(0x0004),
        KEY_ENUMERATE_SUB_KEYS(0x0008),
        KEY_EXECUTE(0x20019),
        KEY_NOTIFY(0x0010),
        KEY_QUERY_VALUE(0x0001),
        KEY_READ(0x20019),
        KEY_SET_VALUE(0x0002),
        KEY_WOW64_32KEY(0x0200),
        KEY_WOW64_64KEY(0x0100),
        KEY_WRITE(0x20006),

        ;

        private final int value;

        RegistryKeyAccess(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    /**
     * see. https://learn.microsoft.com/en-us/dotnet/api/system.security.principal.wellknownsidtype?view=net-10.0
     */
    public enum WellKnownSidType {
        NULL_SID(0),
        WORLD_SID(1),
        LOCAL_SID(2),
        CREATOR_OWNER_SID(3),
        CREATOR_GROUP_SID(4),
        CREATOR_OWNER_SERVER_SID(5),
        CREATOR_GROUP_SERVER_SID(6),
        NT_AUTHORITY_SID(7),
        BUILTIN_DOMAIN_SID(25),
        BUILTIN_ADMINISTRATORS_SID(26),
        BUILTIN_USERS_SID(27),
        BUILTIN_GUESTS_SID(28),

        ;

        private final int value;

        WellKnownSidType(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum SHGetFileInfoFlags {
        SHGFI_ADDOVERLAYS(0x000000020),
        SHGFI_ATTR_SPECIFIED(0x000020000),
        SHGFI_ATTRIBUTES(0x000000800),
        SHGFI_DISPLAYNAME(0x000000200),
        SHGFI_EXETYPE(0x000002000),
        SHGFI_ICON(0x000000100),
        SHGFI_ICONLOCATION(0x000001000),
        SHGFI_LARGEICON(0x000000000),
        SHGFI_LINKOVERLAY(0x000008000),
        SHGFI_OPENICON(0x000000002),
        SHGFI_OVERLAYINDEX(0x000000040),
        SHGFI_PIDL(0x000000008),
        SHGFI_SELECTED(0x000010000),
        SHGFI_SHELLICONSIZE(0x000000004),
        SHGFI_SMALLICON(0x000000001),
        SHGFI_SYSICONINDEX(0x000004000),
        SHGFI_TYPENAME(0x000000400),
        SHGFI_USEFILEATTRIBUTES(0x000000010),
        ;

        private final int value;

        SHGetFileInfoFlags(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum GetDIBitsColorType {
        DIB_RGB_COLORS(0x00),
        DIB_PAL_COLORS(0x01),
        ;

        private final int value;

        GetDIBitsColorType(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum ShellNotifyIconFlags {
        NIM_ADD(0x00000000),
        NIM_MODIFY(0x00000001),
        NIM_DELETE(0x00000002),
        NIM_SETFOCUS(0x00000003),
        NIM_SETVERSION(0x00000004),
        ;

        private final int value;

        ShellNotifyIconFlags(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    // NotifyIconDataW.uFlags
    public enum NotifyIconDataFlags {
        NIF_MESSAGE(0x00000001),
        NIF_ICON(0x00000002),
        NIF_TIP(0x00000004),
        NIF_STATE(0x00000008),
        NIF_INFO(0x00000010),
        NIF_GUID(0x00000020),
        NIF_REALTIME(0x00000040),
        NIF_SHOWTIP(0x00000080),
        ;

        private final int value;

        NotifyIconDataFlags(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    // NotifyIconDataW.dwInfoFlags
    public enum NotifyIconDataInfoFlags {
        NIIF_NONE (0x00000000),
        NIIF_INFO (0x00000001),
        NIIF_WARNING (0x00000002),
        NIIF_ERROR (0x00000003),
        NIIF_USER (0x00000004),
        NIIF_NOSOUND (0x00000010),
        NIIF_LARGE_ICON (0x00000020),
        NIIF_RESPECT_QUIET_TIME (0x00000080),
        NIIF_ICON_MASK (0x0000000F),
        ;
        private final int value;

        NotifyIconDataInfoFlags(int value) {
            this.value = value;
        }
        public int getValue() {
            return value;
        }
    }

    public enum ExtendedWindowStyles {
        WS_EX_ACCEPTFILES(0x00000010),
        WS_EX_APPWINDOW(0x00040000),
        WS_EX_CLIENTEDGE(0x00000200),
        WS_EX_COMPOSITED(0x02000000),
        WS_EX_CONTEXTHELP(0x00000400),
        WS_EX_CONTROLPARENT(0x00010000),
        WS_EX_DLGMODALFRAME(0x00000001),
        WS_EX_LAYERED(0x00080000),
        WS_EX_LAYOUTRTL(0x00400000),
        WS_EX_LEFT(0x00000000),
        WS_EX_LEFTSCROLLBAR(0x00004000),
        WS_EX_LTRREADING(0x00000000),
        WS_EX_MDICHILD(0x00000040),
        WS_EX_NOACTIVATE(0x08000000),
        WS_EX_NOINHERITLAYOUT(0x00100000),
        WS_EX_NOPARENTNOTIFY(0x00000004),
        WS_EX_NOREDIRECTIONBITMAP(0x00200000),
        WS_EX_RIGHT(0x00001000),
        WS_EX_RIGHTSCROLLBAR(0x00000000),
        WS_EX_RTLREADING(0x00002000),
        WS_EX_STATICEDGE(0x00020000),
        WS_EX_TOOLWINDOW(0x00000080),
        WS_EX_TOPMOST(0x00000008),
        WS_EX_TRANSPARENT(0x00000020),
        WS_EX_WINDOWEDGE(0x00000100),
        WS_EX_OVERLAPPEDWINDOW(WS_EX_WINDOWEDGE.value | WS_EX_CLIENTEDGE.value),
        WS_EX_PALETTEWINDOW(WS_EX_WINDOWEDGE.value | WS_EX_TOOLWINDOW.value | WS_EX_TOPMOST.value),
        ;

        private final int value;

        ExtendedWindowStyles(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum WindowStyles {
        WS_BORDER(0x00800000),
        WS_CAPTION(0x00C00000),
        WS_CHILD(0x40000000),
        WS_CHILDWINDOW(0x40000000),
        WS_CLIPCHILDREN(0x02000000),
        WS_CLIPSIBLINGS(0x04000000),
        WS_DISABLED(0x08000000),
        WS_DLGFRAME(0x00400000),
        WS_GROUP(0x00020000),
        WS_HSCROLL(0x00100000),
        WS_ICONIC(0x20000000),
        WS_MAXIMIZE(0x01000000),
        WS_MAXIMIZEBOX(0x00010000),
        WS_MINIMIZE(0x20000000),
        WS_MINIMIZEBOX(0x00020000),
        WS_OVERLAPPED(0x00000000),
        WS_POPUP(0x80000000),
        WS_SIZEBOX(0x00040000),
        WS_SYSMENU(0x00080000),
        WS_TABSTOP(0x00010000),
        WS_THICKFRAME(0x00040000),
        WS_TILED(0x00000000),
        WS_VISIBLE(0x10000000),
        WS_VSCROLL(0x00200000),
        WS_OVERLAPPEDWINDOW(WS_OVERLAPPED.value | WS_CAPTION.value | WS_SYSMENU.value | WS_THICKFRAME.value
                | WS_MINIMIZEBOX.value | WS_MAXIMIZEBOX.value),
        WS_POPUPWINDOW(WS_POPUP.value | WS_BORDER.value | WS_SYSMENU.value),
        WS_TILEDWINDOW(WS_OVERLAPPED.value | WS_CAPTION.value | WS_SYSMENU.value | WS_THICKFRAME.value
                | WS_MINIMIZEBOX.value | WS_MAXIMIZEBOX.value);

        private final int value;

        WindowStyles(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    // WinUser.h
    public enum WindowMessage {
        WM_DESTROY(0x0002),
        WM_APP(0x8000),
        WM_CLOSE(0x0010),
        TRAY_ICON_MSG(WM_APP.value + 1),
        WM_QUERYENDSESSION(0x0011),
        WM_QUIT(0x0012),
        WM_ENDSESSION(0x0016),
        WM_LBUTTONUP(0x0202),
        WM_RBUTTONUP(0x0205),
        ;
        private final int value;

        WindowMessage(int value) {
            this.value = value;
        }
        public int getValue() {
            return value;
        }
        private static final Map<Integer, WindowMessage> map = new HashMap<>();
        static {
            for (WindowMessage msg : WindowMessage.values()) {
                map.put(msg.value, msg);
            }
        }
        public static WindowMessage valueOf(int value) {
            return map.get(value);
        }
    }
    
    // https://learn.microsoft.com/en-us/windows/win32/shell/taskbar#taskbar-creation-notification
    public static final String WM_TASKBAR_CREATED = "TaskbarCreated";

    // WinUser.h #define HWND_MESSAGE     ((HWND)-3)
    public static final long HWND_MESSAGE = -3l;

    // WinUser.h
    public enum LoadImageTypes {
        IMAGE_BITMAP(0),
        IMAGE_ICON(1),
        IMAGE_CURSOR(2),
        ;

        private final int value;

        LoadImageTypes(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    public enum LoadImageFlags {
        LR_DEFAULTCOLOR(0x00000000),
        LR_MONOCHROME(0x00000001),
        LR_COLOR(0x00000002),
        LR_COPYRETURNORG(0x00000004),
        LR_COPYDELETEORG(0x00000008),
        LR_LOADFROMFILE(0x00000010),
        LR_LOADTRANSPARENT(0x00000020),
        LR_DEFAULTSIZE(0x00000040),
        LR_VGACOLOR(0x00000080),
        LR_LOADMAP3DCOLORS(0x00001000),
        LR_CREATEDIBSECTION(0x00002000),
        LR_COPYFROMRESOURCE(0x00004000),
        LR_SHARED(0x00008000),
        ;

        private final int value;

        LoadImageFlags(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }
}
