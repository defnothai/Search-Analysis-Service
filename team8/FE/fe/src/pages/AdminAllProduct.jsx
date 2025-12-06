import { useEffect, useState, useRef } from "react";
import axios from "axios";
import "../Components/AdminAllProduct-modern.css";
import { API_BASE_URL } from "../../config";

function AdminAllProduct({ searchTerm }) {
  const [products, setProducts] = useState([]);
  const [brands, setBrands] = useState([]);
  const [categories, setCategories] = useState([]);
  const [selectedBrand, setSelectedBrand] = useState("");
  const [selectedCategory, setSelectedCategory] = useState("");
  const [showAdvancedSearch, setShowAdvancedSearch] = useState(false);
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [suggestions, setSuggestions] = useState([]);
  const suggestionBoxRef = useRef();
  const inputRef = useRef(null);

  const fetchSuggestions = async (prefix) => {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/api/products/suggestions`,
        {
          params: { prefix, limit: 10 },
        }
      );
      const data = response.data;
      if (Array.isArray(data)) {
        setSuggestions(data);
        setShowSuggestions(true);
      } else {
        setSuggestions([]);
        setShowSuggestions(false);
      }
    } catch (error) {
      console.error("Lỗi khi lấy gợi ý", error);
      setSuggestions([]);
      setShowSuggestions(false);
    }
  };
  useEffect(() => {
    const handleClickOutside = (event) => {
      if (
        suggestionBoxRef.current &&
        !suggestionBoxRef.current.contains(event.target) &&
        inputRef.current &&
        !inputRef.current.contains(event.target)
      ) {
        setShowSuggestions(false);
      }
    };

    document.addEventListener("mousedown", handleClickOutside);
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
    };
  }, []);
  // Pagination states
  const [currentPage, setCurrentPage] = useState(1);
  const [itemsPerPage] = useState(8); // 8 products per page
  const [totalProducts, setTotalProducts] = useState(0);
  const [allProducts, setAllProducts] = useState([]); // Store all products for filtering
  const [refreshTrigger, setRefreshTrigger] = useState(0);

  const handleClearAdvancedSearch = () => {
    setAdvancedSearch({
      query: "",
      minPrice: "",
      maxPrice: "",
      sortField: "price",
      sortOrder: "ASC",
      page: 0,
      size: 10,
    });
    setSelectedBrand("");
    setSelectedCategory("");
    setRefreshTrigger((prev) => prev + 1); // ép useEffect chạy lại
  };
  useEffect(() => {
    const fetchFilters = async () => {
      try {
        const [brandRes, categoryRes] = await Promise.all([
          axios.get(`${API_BASE_URL}/api/brands`, {
            withCredentials: true,
          }),
          axios.get(`${API_BASE_URL}/api/categories`, {
            withCredentials: true,
          }),
        ]);

        const brandList = brandRes.data?.data;
        const categoryList = categoryRes.data?.data;

        setBrands(Array.isArray(brandList) ? brandList : []);
        setCategories(Array.isArray(categoryList) ? categoryList : []);
      } catch (error) {
        console.error("Lỗi khi lấy danh sách brand/category:", error);
      }
    };
    fetchFilters();
  }, []);

  useEffect(() => {
    const getAllProducts = async () => {
      try {
        let data = [];
        let response;
        if (searchTerm.trim()) {
          const token = localStorage.getItem("token"); // hoặc từ Redux, context...

          response = await axios.post(
            `${API_BASE_URL}/api/products/multi-search`,
            {
              query: searchTerm,
              minPrice: parseInt(advancedSearch.minPrice) || 0,
              maxPrice: parseInt(advancedSearch.maxPrice) || 1000000000,
              sortField: advancedSearch.sortField,
              sortOrder: advancedSearch.sortOrder,
              page: advancedSearch.page,
              size: advancedSearch.size,
            },
            {
              headers: {
                Authorization: `Bearer ${token}`,
              },
              withCredentials: true, // nếu backend dùng cookie hoặc session
            }
          );
        } else {
          response = await axios.get(`${API_BASE_URL}/api/products`);
          data = response.data;
        }
        if (searchTerm?.trim()) {
          data = Array.isArray(response.data.results)
            ? response.data.results
            : [];
        } else {
          data = Array.isArray(response.data) ? response.data : [];
        }
        setAllProducts(data);

        // Reset to first page when filters change
        setCurrentPage(1);
      } catch (error) {
        console.error("Lỗi khi lấy sản phẩm:", error);
        setAllProducts([]);
      }
    };

    getAllProducts();
  }, [searchTerm, refreshTrigger]);

  // Filter and paginate products
  useEffect(() => {
    const filtered = allProducts.filter(
      (p) =>
        (selectedBrand
          ? p.brandName?.toLowerCase() === selectedBrand.toLowerCase()
          : true) &&
        (selectedCategory
          ? p.categoryName?.toLowerCase() === selectedCategory.toLowerCase()
          : true)
    );

    const sortedProducts = filtered.sort(
      (a, b) => parseInt(b.id) - parseInt(a.id)
    );
    setTotalProducts(sortedProducts.length);

    // Calculate pagination
    const startIndex = (currentPage - 1) * itemsPerPage;
    const endIndex = startIndex + itemsPerPage;
    const paginatedProducts = sortedProducts.slice(startIndex, endIndex);

    setProducts(paginatedProducts);
  }, [allProducts, selectedBrand, selectedCategory, currentPage, itemsPerPage]);

  // Reset to first page when filters change
  useEffect(() => {
    setCurrentPage(1);
  }, [selectedBrand, selectedCategory]);

  // Helper function for CSS classes (no Tailwind)
  const getButtonClass = (isActive) =>
    isActive ? "filter-btn filter-btn-active" : "filter-btn";

  // Pagination functions
  const totalPages = Math.ceil(totalProducts / itemsPerPage);

  const goToPage = (page) => {
    if (page >= 1 && page <= totalPages) {
      setCurrentPage(page);
    }
  };

  const goToPrevPage = () => {
    if (currentPage > 1) {
      setCurrentPage(currentPage - 1);
    }
  };

  const goToNextPage = () => {
    if (currentPage < totalPages) {
      setCurrentPage(currentPage + 1);
    }
  };

  // Generate page numbers array
  const getPageNumbers = () => {
    const pageNumbers = [];
    const maxVisiblePages = 5;

    if (totalPages <= maxVisiblePages) {
      for (let i = 1; i <= totalPages; i++) {
        pageNumbers.push(i);
      }
    } else {
      const startPage = Math.max(1, currentPage - 2);
      const endPage = Math.min(totalPages, startPage + maxVisiblePages - 1);

      for (let i = startPage; i <= endPage; i++) {
        pageNumbers.push(i);
      }
    }

    return pageNumbers;
  };

  const [advancedSearch, setAdvancedSearch] = useState({
    query: "",
    minPrice: "",
    maxPrice: "",
    sortField: "price",
    sortOrder: "ASC",
    page: 0,
    size: 10,
  });
  const handleAdvancedSearch = async () => {
    try {
      const token = localStorage.getItem("token"); // hoặc từ Redux, context, cookie...

      const response = await axios.post(
        `${API_BASE_URL}/api/products/multi-search`,
        {
          query: advancedSearch.query,
          minPrice: advancedSearch.minPrice
            ? parseInt(advancedSearch.minPrice)
            : 0,
          maxPrice: advancedSearch.maxPrice
            ? parseInt(advancedSearch.maxPrice)
            : 1000000000,
          sortField: advancedSearch.sortField,
          sortOrder: advancedSearch.sortOrder,
          page: advancedSearch.page,
          size: advancedSearch.size,
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true, // nếu backend dùng cookie hoặc session
        }
      );

      const data = response.data?.results || [];
      const filtered = Array.isArray(data)
        ? data.filter(
            (p) =>
              (selectedBrand
                ? p.brandName?.toLowerCase() === selectedBrand.toLowerCase()
                : true) &&
              (selectedCategory
                ? p.categoryName?.toLowerCase() ===
                  selectedCategory.toLowerCase()
                : true)
          )
        : [];

      setProducts(filtered);
    } catch (error) {
      if (error.response) {
        console.error(
          "Lỗi từ server:",
          error.response.status,
          error.response.data
        );
      } else {
        console.error("Lỗi kết nối:", error.message);
      }
      setProducts([]);
    }
  };

  return (
    <div className="admin-products-container">
      <h1 className="admin-products-title">QUẢN LÍ SẢN PHẨM</h1>

      {/* Brand Filter */}
      <div className="filter-section">
        <button
          onClick={() => setSelectedBrand("")}
          className={getButtonClass(selectedBrand === "")}
        >
          Tất cả Brand
        </button>

        {brands.map((brand) => (
          <button
            key={brand.id || brand.name}
            onClick={() => setSelectedBrand(brand.name)}
            className={getButtonClass(selectedBrand === brand.name)}
          >
            {brand.name}
          </button>
        ))}
      </div>

      {/* Category Filter */}
      <div className="filter-section">
        <button
          onClick={() => setSelectedCategory("")}
          className={getButtonClass(selectedCategory === "")}
        >
          Tất cả Category
        </button>
        {categories.map((cate) => (
          <button
            key={cate.id || cate.name}
            onClick={() => setSelectedCategory(cate.name)}
            className={getButtonClass(selectedCategory === cate.name)}
          >
            {cate.name}
          </button>
        ))}
      </div>
      {/* Nút bật/tắt tìm kiếm nâng cao */}
      <div className="toggle-search-container">
        <button
          onClick={() => setShowAdvancedSearch(!showAdvancedSearch)}
          className="toggle-search-btn"
        >
          {showAdvancedSearch
            ? "Ẩn tìm kiếm nâng cao"
            : "Hiện tìm kiếm nâng cao"}
        </button>
      </div>

      {/* Form tìm kiếm nâng cao chỉ hiển thị khi showAdvancedSearch = true */}
      {showAdvancedSearch && (
        <div className="advanced-search-form">
          <h2 className="advanced-search-title"> Tìm kiếm nâng cao</h2>
          <div className="search-grid">
            <div className="search-field">
              <label>Từ khóa</label>
              <div style={{ position: "relative", width: "100%" }}>
                <input
                  ref={inputRef}
                  type="text"
                  placeholder="Nhập từ khóa..."
                  value={advancedSearch.query}
                  onChange={(e) => {
                    const value = e.target.value;
                    setAdvancedSearch({ ...advancedSearch, query: value });

                    if (value.trim().length > 0) {
                      fetchSuggestions(value);
                      setShowSuggestions(true);
                    } else {
                      setSuggestions([]);
                      setShowSuggestions(false);
                    }
                  }}
                  className="form-control"
                />

                {showSuggestions && suggestions.length > 0 && (
                  <ul
                    ref={suggestionBoxRef}
                    style={{
                      position: "absolute",
                      top: "100%",
                      left: 0,
                      width: "100%",
                      background: "#fff",
                      border: "1px solid #ccc",
                      borderTop: "none",
                      zIndex: 9999,
                      maxHeight: "250px",
                      overflowY: "auto",
                      boxShadow: "0 4px 8px rgba(0,0,0,0.1)",
                      margin: 0,
                      padding: 0,
                      listStyle: "none",
                    }}
                  >
                    {suggestions.map((item, index) => (
                      <li
                        key={index}
                        tabIndex={0}
                        onMouseDown={() => {
                          setAdvancedSearch({ ...advancedSearch, query: item });
                          setShowSuggestions(false);
                        }}
                        style={{
                          padding: "10px 12px",
                          cursor: "pointer",
                          borderBottom: "1px solid #eee",
                          fontSize: "15px",
                        }}
                        onMouseEnter={(e) => {
                          e.target.style.backgroundColor = "#f0f0f0";
                        }}
                        onMouseLeave={(e) => {
                          e.target.style.backgroundColor = "#fff";
                        }}
                      >
                        {item}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
            <div className="search-field">
              <label>Giá tối thiểu</label>
              <input
                type="number"
                placeholder="0"
                value={advancedSearch.minPrice}
                onChange={(e) =>
                  setAdvancedSearch({
                    ...advancedSearch,
                    minPrice: e.target.value,
                  })
                }
              />
            </div>
            <div className="search-field">
              <label>Giá tối đa</label>
              <input
                type="number"
                placeholder="999999"
                value={advancedSearch.maxPrice}
                onChange={(e) =>
                  setAdvancedSearch({
                    ...advancedSearch,
                    maxPrice: e.target.value,
                  })
                }
              />
            </div>
            <div className="search-field">
              <label>Sắp xếp theo</label>
              <select
                value={advancedSearch.sortField}
                onChange={(e) =>
                  setAdvancedSearch({
                    ...advancedSearch,
                    sortField: e.target.value,
                  })
                }
              >
                <option value="price">Giá</option>
                <option value="name">Tên</option>
              </select>
            </div>
            <div className="search-field">
              <label>Thứ tự</label>
              <select
                value={advancedSearch.sortOrder}
                onChange={(e) =>
                  setAdvancedSearch({
                    ...advancedSearch,
                    sortOrder: e.target.value,
                  })
                }
              >
                <option value="ASC">Tăng dần</option>
                <option value="DESC">Giảm dần</option>
              </select>
            </div>
            <button
              onClick={handleAdvancedSearch}
              className="search-btn primary"
            >
              Tìm kiếm
            </button>
            <button
              onClick={handleClearAdvancedSearch}
              className="search-btn secondary"
            >
              Xóa dữ liệu
            </button>
          </div>
        </div>
      )}

      {/* Product Table */}
      <div className="table-container">
        <table className="admin-products-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Tên</th>
              <th>Danh mục</th>
              <th>Thương hiệu</th>
              <th>Giá</th>
              <th>Trạng thái</th>
              <th>Duyệt</th>
            </tr>
          </thead>

          <tbody>
            {products.length > 0 ? (
              products.map((product) => (
                <tr key={product.id}>
                  <td className="product-id">{product.id}</td>
                  <td>{product.name}</td>
                  <td>{product.categoryName || "Không có"}</td>
                  <td>{product.brandName || "Không có"}</td>
                  <td className="price-cell">
                    {product.price.toLocaleString()} ₫
                  </td>
                  <td>
                    {product.status === "ACTIVE"
                      ? "🟢 Đang bán"
                      : product.status === "INACTIVE"
                      ? "🟡 Tạm ngưng"
                      : product.status === "DELETED"
                      ? "🔴 Đã xóa"
                      : "❓ Không rõ"}
                  </td>

                  <td>
                    {product.isApproved ? "✔️ Đã duyệt" : "❌ Chưa duyệt"}
                  </td>
                </tr>
              ))
            ) : (
              <tr>
                <td colSpan="7" className="no-data">
                  Không có sản phẩm nào.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="pagination-container">
          <div className="pagination-info">
            <span>
              Hiển thị {(currentPage - 1) * itemsPerPage + 1} -{" "}
              {Math.min(currentPage * itemsPerPage, totalProducts)}
              trong tổng số {totalProducts} sản phẩm
            </span>
          </div>

          <div className="pagination">
            <button
              className="pagination-btn prev"
              onClick={goToPrevPage}
              disabled={currentPage === 1}
            >
              « Trước
            </button>

            {getPageNumbers().map((pageNum) => (
              <button
                key={pageNum}
                className={`pagination-btn ${
                  currentPage === pageNum ? "active" : ""
                }`}
                onClick={() => goToPage(pageNum)}
              >
                {pageNum}
              </button>
            ))}

            <button
              className="pagination-btn next"
              onClick={goToNextPage}
              disabled={currentPage === totalPages}
            >
              Tiếp »
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

export default AdminAllProduct;
