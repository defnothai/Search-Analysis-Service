import React, { useState, useEffect, useRef } from "react";
import Filter from "./Filter.jsx";
import Header from "./Header.jsx";
import CreateProductForm from "./CreateProductForm.jsx";
import AdminAllProduct from "../pages/AdminAllProduct.jsx";
import CreateBrandForm from "./CreateBrandForm.jsx";
import CreateCateForm from "./CreateCateForm.jsx";
import axios from "axios";
import "./AdminPage.css";
import TermPopup from "./TermPopup.jsx";
function AdminPage() {
  const [showForm, setShowForm] = useState(false);
  const [showForm1, setShowForm1] = useState(false);
  const [showForm3, setShowForm3] = useState(false);
  const [searchTerm, setSearchTerm] = useState("");
  const [suggestions, setSuggestions] = useState([]);
  const [showSuggestions, setShowSuggestions] = useState(false);
  const suggestionBoxRef = useRef();
  const [showTermPopup, setShowTermPopup] = useState(false);
  useEffect(() => {
    const handleClickOutside = (event) => {
      if (
        suggestionBoxRef.current &&
        !suggestionBoxRef.current.contains(event.target) &&
        event.target.tagName !== "INPUT"
      ) {
        setShowSuggestions(false);
      }
    };
    document.addEventListener("click", handleClickOutside);
    return () => document.removeEventListener("click", handleClickOutside);
  }, []);

  const fetchSuggestions = async (prefix) => {
    try {
      const response = await axios.get("/api/products/suggestions", {
        params: { prefix, limit: 10 },
      });

      const data = response.data;
      if (Array.isArray(data)) {
        setSuggestions(data);
        setShowSuggestions(true);
      } else {
        console.warn("Dữ liệu không phải mảng:", data);
        setSuggestions([]);
        setShowSuggestions(false);
      }
    } catch (error) {
      console.error("Lỗi khi lấy gợi ý", error);
      setSuggestions([]);
      setShowSuggestions(false);
    }
  };

  const handleSearchChange = (e) => {
    const value = e.target.value;
    setSearchTerm(value);
    if (value.length >= 1) {
      fetchSuggestions(value);
    } else {
      setSuggestions([]);
      setShowSuggestions(false);
    }
  };

  const handleFileUpload = async (event, endpoint) => {
    const files = event.target.files;
    if (!files.length) return;
    const formData = new FormData();
    for (let i = 0; i < files.length; i++) {
      formData.append("file", files[i]);
    }
    try {
      const response = await axios.post(endpoint, formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      alert(response.data.message || "Upload file thành công");
    } catch (error) {
      console.error("Upload lỗi", error);
      alert("Upload thất bại");
    }
  };

  return (
    <>
      <Header />
      <div className="admin-container">
        {/* <div className="admin-search-section">
                    <div className="search-bar">
                        <span className="search-icon">
                            <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5"
                                stroke="currentColor" className="search-svg">
                                <path strokeLinecap="round" strokeLinejoin="round"
                                    d="m21 21-5.197-5.197m0 0A7.5 7.5 0 1 0 5.196 5.196a7.5 7.5 0 0 0 10.607 10.607Z" />
                            </svg>
                        </span>
                        <input
                            type="text"
                            placeholder="Tìm kiếm sản phẩm..."
                            value={searchTerm}
                            onChange={handleSearchChange}
                            onFocus={() => {
                                if (suggestions.length > 0) setShowSuggestions(true);
                            }}
                            onBlur={() => {
                                setTimeout(() => setShowSuggestions(false), 200);
                            }}
                            className="search-input"
                        />

                    </div>
                    {showSuggestions && suggestions.length > 0 && (
                        <ul ref={suggestionBoxRef} className="suggestions-list">
                            {suggestions.map((item, index) => (
                                <li
                                    key={index}
                                    className="suggestion-item"
                                    onClick={() => {
                                        setSearchTerm(item);
                                        setShowSuggestions(false);
                                    }}
                                >
                                    {item}
                                </li>
                            ))}
                        </ul>
                    )}
                </div> */}

        <div className="admin-buttons">
          <button
            onClick={() => setShowForm(true)}
            className="admin-btn primary"
          >
            Tạo sản phẩm
          </button>
          <button
            onClick={() => setShowForm1(true)}
            className="admin-btn primary"
          >
            Tạo brand
          </button>
          <button
            onClick={() => setShowForm3(true)}
            className="admin-btn primary"
          >
            Tạo Category
          </button>
          <button
            onClick={() => setShowTermPopup(true)}
            className="admin-btn secondary"
          >
            Xem từ khóa
          </button>
          <input
            type="file"
            id="brandInput"
            hidden
            multiple
            onChange={(e) => handleFileUpload(e, "/api/brands/upload")}
          />
          <button
            onClick={() => document.getElementById("brandInput").click()}
            className="admin-btn secondary"
          >
            Import Brand
          </button>

          <input
            type="file"
            id="categoryInput"
            hidden
            multiple
            onChange={(e) => handleFileUpload(e, "/api/categories/upload")}
          />
          <button
            onClick={() => document.getElementById("categoryInput").click()}
            className="admin-btn secondary"
          >
            Import Category
          </button>

          <input
            type="file"
            id="productInput"
            hidden
            multiple
            onChange={(e) => handleFileUpload(e, "/api/products/upload")}
          />
          <button
            onClick={() => document.getElementById("productInput").click()}
            className="admin-btn secondary"
          >
            Import Product
          </button>
        </div>

        <div className="admin-content">
          <AdminAllProduct searchTerm={searchTerm} />
        </div>
      </div>

      {showForm && <CreateProductForm onClose={() => setShowForm(false)} />}
      {showForm1 && <CreateBrandForm onClose={() => setShowForm1(false)} />}
      {showForm3 && <CreateCateForm onClose={() => setShowForm3(false)} />}
      {showTermPopup && <TermPopup onClose={() => setShowTermPopup(false)} />}
    </>
  );
}

export default AdminPage;
