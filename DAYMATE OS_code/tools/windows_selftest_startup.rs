//! Minimal Windows x86_64 startup shim for the offline DAYMATE core self-test.
//!
//! This file exists only because the available Windows host has Rust but no
//! Visual Studio C runtime import libraries. It is development tooling, not
//! part of DAYMATE OS, AOSP, an Android app or a shipped binary.
//!
//! It provides:
//! - a `mainCRTStartup` entry point;
//! - TLS storage needed by Rust's thread-local machinery;
//! - the `type_info` vtable expected by the compiler's panic runtime;
//! - allocator shims backed by the Windows process heap.

extern "C" {
    fn main() -> u8;
    fn ExitProcess(code: u32) -> !;
    fn TlsAlloc() -> u32;
    fn GetProcessHeap() -> *mut core::ffi::c_void;
    fn HeapAlloc(heap: *mut core::ffi::c_void, flags: u32, bytes: usize) -> *mut u8;
    fn HeapFree(heap: *mut core::ffi::c_void, flags: u32, ptr: *mut u8) -> i32;
    fn HeapReAlloc(heap: *mut core::ffi::c_void, flags: u32, ptr: *mut u8, bytes: usize)
        -> *mut u8;
}

#[export_name = "__rustc::__rust_alloc"]
pub extern "C" fn rust_alloc(size: usize, _align: usize) -> *mut u8 {
    unsafe { HeapAlloc(GetProcessHeap(), 0, size) }
}

#[export_name = "__rustc::__rust_dealloc"]
pub extern "C" fn rust_dealloc(ptr: *mut u8, _size: usize, _align: usize) {
    unsafe {
        HeapFree(GetProcessHeap(), 0, ptr);
    }
}

#[export_name = "__rustc::__rust_realloc"]
pub extern "C" fn rust_realloc(
    ptr: *mut u8,
    _size: usize,
    _align: usize,
    new_size: usize,
) -> *mut u8 {
    unsafe { HeapReAlloc(GetProcessHeap(), 0, ptr, new_size) }
}

#[export_name = "__rustc::__rust_alloc_zeroed"]
pub extern "C" fn rust_alloc_zeroed(size: usize, _align: usize) -> *mut u8 {
    unsafe { HeapAlloc(GetProcessHeap(), 0x0008, size) }
}

#[export_name = "__rustc::__rust_no_alloc_shim_is_unstable_v2"]
pub extern "C" fn rust_no_alloc_shim_is_unstable_v2() {}

// Rust 1.99 emits v0-mangled references for these allocator shims.
#[export_name = "_RNvCs5fGHjzWXRav_7___rustc12___rust_alloc"]
pub extern "C" fn rust_alloc_v0(size: usize, _align: usize) -> *mut u8 {
    rust_alloc(size, 8)
}

#[export_name = "_RNvCs5fGHjzWXRav_7___rustc19___rust_alloc_zeroed"]
pub extern "C" fn rust_alloc_zeroed_v0(size: usize, _align: usize) -> *mut u8 {
    rust_alloc_zeroed(size, 8)
}

#[export_name = "_RNvCs5fGHjzWXRav_7___rustc14___rust_dealloc"]
pub extern "C" fn rust_dealloc_v0(ptr: *mut u8, size: usize, align: usize) {
    rust_dealloc(ptr, size, align)
}

#[export_name = "_RNvCs5fGHjzWXRav_7___rustc14___rust_realloc"]
pub extern "C" fn rust_realloc_v0(
    ptr: *mut u8,
    size: usize,
    align: usize,
    new_size: usize,
) -> *mut u8 {
    rust_realloc(ptr, size, align, new_size)
}

#[export_name = "_RNvCs5fGHjzWXRav_7___rustc35___rust_no_alloc_shim_is_unstable_v2"]
pub extern "C" fn rust_no_alloc_shim_is_unstable_v2_v0() {}

core::arch::global_asm!(
    r#"
    .data
    .globl _tls_index
    _tls_index:
    .long 0

    .globl daymate_tls_buffer
    daymate_tls_buffer:
    .zero 16384

    .data
    .globl "??_7type_info@@6B@"
    "??_7type_info@@6B@":
    .quad 0, 0, 0, 0, 0, 0, 0, 0
    "#
);

extern "C" {
    static mut _tls_index: u32;
    static mut daymate_tls_buffer: [u8; 16384];
}

unsafe fn install_tls(index: u32) {
    core::arch::asm!(
        "mov rax, gs:[0x58]",
        "mov [rax + {index}*8], {buffer}",
        index = in(reg) index as u64,
        buffer = in(reg) core::ptr::addr_of_mut!(daymate_tls_buffer) as u64,
        out("rax") _,
        options(nostack),
    );
    _tls_index = index;
}

#[no_mangle]
pub extern "C" fn mainCRTStartup() -> ! {
    unsafe {
        let index = TlsAlloc();
        if index == u32::MAX {
            ExitProcess(1);
        }
        install_tls(index);
    }
    let code = unsafe { main() };
    unsafe { ExitProcess(code as u32) }
}
