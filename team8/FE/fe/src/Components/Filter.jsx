import { useEffect, useRef, useState } from "react";
import "./Filter.css";
function Filter({ products, onFilter }) {
    const [showContent, setShowContent] = useState(false);
    const [filterValue, setFilterValue] = useState("name");
    const dropdownRef = useRef(null);

    useEffect(() => {
        function handleClickOutside(event) {
            if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
                setShowContent(false);
            }
        }
        document.addEventListener("mousedown", handleClickOutside);
        return () => document.removeEventListener("mousedown", handleClickOutside);
    }, []);

    // Xử lý thay đổi sort
    const handleFilterChange = (e) => {
        const value = e.target.value;
        setFilterValue(value);

        let filter = [...products];
        if (value === "name") {
            filter.sort((a, b) => a.name.localeCompare(b.name));
        } else if (value === "price") {
            filter.sort((a, b) => a.price - b.price);
        } else if (value === "category") {
            filter.sort((a, b) => a.category.localeCompare(b.category));
        }

        onFilter(filter); // send sorted data back to parent
    };

    return (
        <div className="relative inline-block text-left">
            {/* Nút mở Filter */}
            <button
                onClick={() => setShowContent(!showContent)}
                className="flex items-center gap-2 bg-white border px-4 py-2 rounded-lg shadow hover:bg-gray-100 transition"
            >
                <svg
                    xmlns="http://www.w3.org/2000/svg"
                    fill="none"
                    viewBox="0 0 24 24"
                    strokeWidth={1.5}
                    stroke="currentColor"
                    className="w-5 h-5 text-gray-700"
                >
                    <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        d="M10.5 6h9.75M10.5 6a1.5 1.5 0 11-3 0m3
              0a1.5 1.5 0 10-3 0M3.75 6H7.5m3
              12h9.75m-9.75 0a1.5 1.5 0
              01-3 0m3 0a1.5 1.5 0
              00-3 0m-3.75 0H7.5m9-6h3.75m-3.75
              0a1.5 1.5 0 01-3 0m3
              0a1.5 1.5 0 00-3 0m-9.75
              0h9.75"
                    />
                </svg>
                <span className="text-gray-700 font-medium">Filter</span>
            </button>

            {/* Dropdown */}
            {showContent && (
                <div className="absolute right-0 mt-2 w-44 origin-top-right rounded-lg bg-white border shadow-lg p-3 z-50">

                    <select
                        value={filterValue}
                        onChange={handleFilterChange}
                        className="w-full border rounded-lg p-2 focus:outline-none focus:ring-2 focus:ring-red-400"
                    >
                        <option value="name">Phổ biến</option>
                        <option value="price">Mới Nhất</option>
                        <option value="category">Bán chạy</option>
                    </select>
                </div>
            )}
        </div>
    );
}


export default Filter
