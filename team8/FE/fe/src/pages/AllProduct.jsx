import { useEffect, useState, useRef } from "react";
import axios from "axios";
import "../Components/AllProduct-desktop.css";
import { API_BASE_URL } from "../../config";
function AllProduct({ searchTerm = "" }) {
  const [products, setProducts] = useState([]);
  const [brands, setBrands] = useState([]);
  const [categories, setCategories] = useState([]);
  const [selectedBrand, setSelectedBrand] = useState("");
  const [selectedCategory, setSelectedCategory] = useState("");
  const [showAdvancedSearch, setShowAdvancedSearch] = useState(false);
  const [refreshTrigger, setRefreshTrigger] = useState(0);

  const [advancedSearch, setAdvancedSearch] = useState({
    query: "",
    minPrice: "",
    maxPrice: "",
    sortField: "price",
    sortOrder: "ASC",
    page: 0,
    size: 20,
  });
  const [productDetail, setProductDetail] = useState(null);
  const [showModal, setShowModal] = useState(false);
  const [relatedProducts, setRelatedProducts] = useState([]);
  const inputRef = useRef(null);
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
  const [suggestions, setSuggestions] = useState([]);

  const [showSuggestions, setShowSuggestions] = useState(false);
  const suggestionBoxRef = useRef(null);
  const [currentPage, setCurrentPage] = useState(1);
  const itemsPerPage = 8;
  const totalProducts = products.length;
  const totalPages = Math.ceil(totalProducts / itemsPerPage);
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
    const fetchProducts = async () => {
      try {
        let response;

        if (searchTerm?.trim()) {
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
          response = await axios.get(`${API_BASE_URL}/api/products`, {
            withCredentials: true,
          });
        }
        let data = [];
        if (searchTerm?.trim()) {
          data = Array.isArray(response.data.results)
            ? response.data.results
            : [];
        } else {
          data = Array.isArray(response.data) ? response.data : [];
        }

        const filtered = data.filter(
          (p) =>
            p.status === "ACTIVE" &&
            p.isApproved === true &&
            (!selectedBrand ||
              p.brandName?.toLowerCase() === selectedBrand.toLowerCase()) &&
            (!selectedCategory ||
              p.categoryName?.toLowerCase() === selectedCategory.toLowerCase())
        );

        const sorted = filtered.sort((a, b) => parseInt(b.id) - parseInt(a.id));
        setProducts(sorted);
        setCurrentPage(1);
      } catch (error) {
        console.error("Lỗi khi lấy sản phẩm:", error);
        setProducts([]);
      }
    };

    fetchProducts();
  }, [searchTerm, selectedBrand, selectedCategory, refreshTrigger]);

  useEffect(() => {
    const fetchFilters = async () => {
      try {
        const [brandRes, categoryRes] = await Promise.all([
          axios.get(`${API_BASE_URL}/api/brands`),
          axios.get(`${API_BASE_URL}/api/categories`),
        ]);
        setBrands(brandRes.data?.data || []);
        setCategories(categoryRes.data?.data || []);
      } catch (error) {
        console.error("Error fetching filters:", error);
      }
    };
    fetchFilters();
  }, []);

  const fetchProductDetail = async (id) => {
    try {
      // Lấy chi tiết sản phẩm
      const response = await axios.get(`${API_BASE_URL}/api/products/${id}`);
      const detail = response.data;
      setProductDetail(detail);
      setShowModal(true);

      let related = [];

      const nameRes = await axios.post(
        `${API_BASE_URL}/api/analytics/search/recommendations`,
        {
          searchRequests: {
            query: detail.name,
            page: 0,
            size: 10,
          },
          productId: detail.id,
        },
        {
          headers: {
            Authorization: `Bearer ${localStorage.getItem("token")}`,
          },
          withCredentials: true,
        }
      );

      const rawNameRelated = nameRes.data;
      const nameRelated = Array.isArray(rawNameRelated)
        ? rawNameRelated
        : rawNameRelated
        ? [rawNameRelated]
        : [];

      // Nếu có kết quả theo tên → dùng
      if (nameRelated.length > 1) {
        related = nameRelated;
      } else {
        // Nếu không có → tìm theo category
        const categoryRes = await axios.get(`${API_BASE_URL}/api/products`);
        const allProducts = Array.isArray(categoryRes.data)
          ? categoryRes.data
          : [];

        related = allProducts.filter(
          (p) =>
            p.categoryName?.toLowerCase() ===
              detail.categoryName?.toLowerCase() && p.id !== detail.id
        );
      }

      // Lấy tối đa 3 sản phẩm liên quan
      const filteredRelated = related.slice(0, 6);
      setRelatedProducts(filteredRelated);
    } catch (error) {
      console.error(
        "Error fetching product detail or related products:",
        error
      );
      setProductDetail(null);
      setRelatedProducts([]);
    }
  };

  const handleAdvancedSearch = async () => {
    try {
      const token = localStorage.getItem("token"); // hoặc từ Redux, context...

      const response = await axios.post(
        `${API_BASE_URL}/api/products/multi-search`,
        {
          query: advancedSearch.query,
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

      const data = response.data?.results || [];
      const filtered = data.filter(
        (p) =>
          (selectedBrand
            ? p.brandName?.toLowerCase() === selectedBrand.toLowerCase()
            : true) &&
          (selectedCategory
            ? p.categoryName?.toLowerCase() === selectedCategory.toLowerCase()
            : true)
      );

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
    setRefreshTrigger((prev) => prev + 1);
  };
  // Pagination functions
  const getCurrentPageProducts = () => {
    const startIndex = (currentPage - 1) * itemsPerPage;
    const endIndex = startIndex + itemsPerPage;
    return products.slice(startIndex, endIndex);
  };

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

  const getPageNumbers = () => {
    const pages = [];
    const maxVisiblePages = 5;

    if (totalPages <= maxVisiblePages) {
      for (let i = 1; i <= totalPages; i++) {
        pages.push(i);
      }
    } else {
      if (currentPage <= 3) {
        for (let i = 1; i <= 4; i++) {
          pages.push(i);
        }
        pages.push("...");
        pages.push(totalPages);
      } else if (currentPage >= totalPages - 2) {
        pages.push(1);
        pages.push("...");
        for (let i = totalPages - 3; i <= totalPages; i++) {
          pages.push(i);
        }
      } else {
        pages.push(1);
        pages.push("...");
        for (let i = currentPage - 1; i <= currentPage + 1; i++) {
          pages.push(i);
        }
        pages.push("...");
        pages.push(totalPages);
      }
    }

    return pages;
  };

  return (
    <div className="all-products">
      <h1 className="products-title">Danh Sách Sản Phẩm</h1>

      {/* Filter buttons */}
      <div className="filter-buttons">
        <select
          value={selectedBrand}
          onChange={(e) => setSelectedBrand(e.target.value)}
          className="form-control"
        >
          <option value="">Tất cả Brand</option>
          {brands.map((brand) => (
            <option key={brand.id} value={brand.name}>
              {brand.name}
            </option>
          ))}
        </select>

        <select
          value={selectedCategory}
          onChange={(e) => setSelectedCategory(e.target.value)}
          className="form-control"
        >
          <option value="">Tất cả Category</option>
          {categories.map((category) => (
            <option key={category.id} value={category.name}>
              {category.name}
            </option>
          ))}
        </select>

        <button
          onClick={() => setShowAdvancedSearch(!showAdvancedSearch)}
          className="search-toggle-btn"
        >
          {showAdvancedSearch
            ? "Ẩn tìm kiếm nâng cao"
            : "Hiện tìm kiếm nâng cao"}
        </button>
      </div>

      {/* Form nâng cao */}
      {showAdvancedSearch && (
        <div className="filter-section">
          <h2> Tìm kiếm nâng cao</h2>
          <div className="form-grid">
            <div style={{ position: "relative", width: "100%" }}>
              <input
                ref={inputRef}
                type="text"
                placeholder="Từ khóa"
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
                style={{
                  padding: "8px",
                  border: "1px solid #ccc",
                  borderRadius: "4px",
                  width: "100%",
                  fontSize: "16px",
                }}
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
                    zIndex: 1000,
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
            <input
              type="number"
              placeholder="Giá tối thiểu"
              value={advancedSearch.minPrice}
              onChange={(e) =>
                setAdvancedSearch({
                  ...advancedSearch,
                  minPrice: e.target.value,
                })
              }
              className="form-control"
            />
            <input
              type="number"
              placeholder="Giá tối đa"
              value={advancedSearch.maxPrice}
              onChange={(e) =>
                setAdvancedSearch({
                  ...advancedSearch,
                  maxPrice: e.target.value,
                })
              }
              className="form-control"
            />
            <select
              value={advancedSearch.sortField}
              onChange={(e) =>
                setAdvancedSearch({
                  ...advancedSearch,
                  sortField: e.target.value,
                })
              }
              className="form-control"
            >
              <option value="price">Sắp xếp theo Giá</option>
              <option value="name">Sắp xếp theo Tên</option>
            </select>
            <select
              value={advancedSearch.sortOrder}
              onChange={(e) =>
                setAdvancedSearch({
                  ...advancedSearch,
                  sortOrder: e.target.value,
                })
              }
              className="form-control"
            >
              <option value="ASC">Tăng dần</option>
              <option value="DESC">Giảm dần</option>
            </select>
          </div>
          <button onClick={handleAdvancedSearch} className="filter-btn">
            Tìm kiếm
          </button>
          <button
            onClick={handleClearAdvancedSearch}
            className="filter-btn"
            style={{
              backgroundColor: "#f5f5f5",
              color: "#333",
              border: "1px solid #ccc",
            }}
          >
            Xóa dữ liệu
          </button>
        </div>
      )}

      {/* Hiển thị sản phẩm - Grid View Only */}
      <div className="products-grid">
        {getCurrentPageProducts() && getCurrentPageProducts().length > 0 ? (
          getCurrentPageProducts().map((product) => (
            <div
              key={product.id}
              onClick={() => fetchProductDetail(product.id)}
              className="product-card"
            >
              <img
                src={`https://picsum.photos/400/300?random=${product.id}`}
                alt={product.name}
              />
              <h3>{product.name}</h3>
              <p className="category">
                <strong>Danh mục:</strong> {product.categoryName || "Không có"}
              </p>
              <p className="brand">
                <strong>Thương hiệu:</strong> {product.brandName || "Không có"}
              </p>
              <p className="price">{product.price.toLocaleString()} ₫</p>
            </div>
          ))
        ) : (
          <div className="no-products">
            <p>Không có sản phẩm nào hoặc đang tải...</p>
          </div>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="pagination-container">
          <button
            className="pagination-btn pagination-btn-prev"
            onClick={goToPrevPage}
            disabled={currentPage === 1}
          >
            ← Trước
          </button>

          <div className="pagination-numbers">
            {getPageNumbers().map((page, index) =>
              page === "..." ? (
                <span key={index} className="pagination-ellipsis">
                  ...
                </span>
              ) : (
                <button
                  key={index}
                  className={`pagination-btn ${
                    currentPage === page ? "pagination-btn-active" : ""
                  }`}
                  onClick={() => goToPage(page)}
                >
                  {page}
                </button>
              )
            )}
          </div>

          <button
            className="pagination-btn pagination-btn-next"
            onClick={goToNextPage}
            disabled={currentPage === totalPages}
          >
            Sau →
          </button>

          <div className="pagination-info">
            Trang {currentPage} / {totalPages} (Tổng {totalProducts} sản phẩm)
          </div>
        </div>
      )}
      {showModal && productDetail && (
        <div className="modal-overlay">
          <div className="modal-content">
            <button onClick={() => setShowModal(false)} className="modal-close">
              ✖
            </button>
            <img
              src={`https://picsum.photos/600/400?random=${productDetail.id}`}
              alt={productDetail.name}
              className="modal-image"
            />
            <h2 className="modal-title">{productDetail.name}</h2>
            <div className="modal-details">
              <p>
                <strong>Mô tả:</strong> {productDetail.description}
              </p>
              <p>
                <strong>Danh mục:</strong> {productDetail.categoryName}
              </p>
              <p>
                <strong>Thương hiệu:</strong> {productDetail.brandName}
              </p>
            </div>
            <p className="modal-price">
              {productDetail.price.toLocaleString()} ₫
            </p>

            {/* Sản phẩm liên quan */}
            {relatedProducts.length > 0 && (
              <div className="related-products">
                <h3>🧩 Sản phẩm liên quan</h3>
                <div className="related-products-grid">
                  {relatedProducts.map((item) => (
                    <div
                      key={item.id}
                      className="related-product-item"
                      onClick={() => fetchProductDetail(item.id)}
                    >
                      <img
                        src={`https://picsum.photos/80/80?random=${item.id}`}
                        alt={item.name}
                        className="related-product-image"
                      />
                      <div className="related-product-info">
                        <h4>{item.name}</h4>
                        <p>{item.price.toLocaleString()} ₫</p>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default AllProduct;
