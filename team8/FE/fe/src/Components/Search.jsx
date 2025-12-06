import React, { useState, useEffect, useRef } from "react";
import axios from "axios";
import { API_BASE_URL } from "../../config.js";
import Filter from "./Filter.jsx";
import AllProduct from "../pages/AllProduct.jsx";
import Header from "./Header.jsx";
import "./Search.css";

function Search() {
  const [searchTerm, setSearchTerm] = useState("");
  const [suggestions, setSuggestions] = useState([]);
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [isGroupedSuggestions, setIsGroupedSuggestions] = useState(false);
  const suggestionBoxRef = useRef();
  const [confirmedSearchTerm, setConfirmedSearchTerm] = useState("");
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
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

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
        setIsGroupedSuggestions(false);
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

  const fetchTrendingTerms = async () => {
    try {
      const from = "2024-10-01T00:00:00Z";
      const to = "2026-10-07T23:59:59Z";
      const token = localStorage.getItem("token"); // hoặc từ Redux, context...
      const response = await axios.get(
        `${API_BASE_URL}/api/analytics/search/trending`,
        {
          params: { from, to, topK: 3 },

          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true, // nếu backend dùng cookie hoặc session
        }
      );
      const data = response.data;
      return Array.isArray(data) ? data : [];
    } catch (error) {
      console.error("Lỗi khi lấy trending terms:", error);
      return [];
    }
  };

  const fetchTopTerms = async () => {
    try {
      const token = localStorage.getItem("token"); // hoặc từ Redux, context...
      const response = await axios.get(
        `${API_BASE_URL}/api/analytics/search/top-terms`,
        {
          params: {
            from: "2024-10-03T00:00:00Z",
            to: "2026-10-06T23:59:59Z",
            size: 3,
          },

          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true, // nếu backend dùng cookie hoặc session
        }
      );
      const data = response.data;
      return Array.isArray(data) ? data : [];
    } catch (error) {
      console.error("Lỗi khi lấy top term:", error);
      return [];
    }
  };

  const fetchRecentSearches = async () => {
    try {
      const token = localStorage.getItem("token"); // hoặc từ Redux, context...
      const recentRes = await axios.get(
        `${API_BASE_URL}/api/analytics/search/recent-searches`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true, // nếu backend dùng cookie hoặc session
        }
      );
      console.log("📦 recentRes.data:", recentRes.data);

      const recentRaw = Array.isArray(recentRes.data) ? recentRes.data : [];
      const recent = [...new Set(recentRaw)].slice(0, 3);

      const topTerms = await fetchTopTerms();
      const trendingTerms = await fetchTrendingTerms();

      const combined = [];

      if (recent.length > 0) {
        combined.push({ label: "🔄 Tìm kiếm gần đây", items: recent });
      }

      if (topTerms.length > 0) {
        combined.push({ label: "🔥 Từ khóa phổ biến", items: topTerms });
      }

      if (trendingTerms.length > 0) {
        combined.push({
          label: "📈 Từ khóa đang thịnh hành",
          items: trendingTerms,
        });
      }

      setSuggestions(combined);
      setIsGroupedSuggestions(true);
      setShowSuggestions(true);
    } catch (error) {
      console.error("Lỗi khi lấy gợi ý tổng hợp:", error);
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
      fetchRecentSearches();
    }
  };

  return (
    <>
      <Header />
      <div className="search-main-container">
        <div className="search-wrapper">
          <div className="search-bar">
            <span className="search-icon">
              <svg
                xmlns="http://www.w3.org/2000/svg"
                fill="none"
                viewBox="0 0 24 24"
                strokeWidth="1.5"
                stroke="currentColor"
                className="search-svg"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  d="m21 21-5.197-5.197m0 0A7.5 7.5 0 1 0 5.196 5.196a7.5 7.5 0 0 0 10.607 10.607Z"
                />
              </svg>
            </span>
            <input
              type="text"
              placeholder="Tìm kiếm các sản phẩm..."
              className="search-input"
              value={searchTerm}
              onChange={handleSearchChange}
              onFocus={() => {
                // Hiện suggestions ngay khi click vào ô search
                if (searchTerm.length === 0) {
                  fetchRecentSearches();
                } else {
                  setShowSuggestions(true);
                }
              }}
              onBlur={(e) => {
                // Delay để cho phép click vào suggestion item
                setTimeout(() => {
                  if (!suggestionBoxRef.current?.contains(e.relatedTarget)) {
                    setShowSuggestions(false);
                  }
                }, 150);
              }}
            />
            {searchTerm && (
              <button
                className="clear-button"
                onClick={() => {
                  setSearchTerm("");
                  setConfirmedSearchTerm("");
                  fetchRecentSearches();
                }}
                aria-label="Xóa từ khóa"
              >
                ×
              </button>
            )}

            <button
              className="search-button"
              onClick={() => {
                setConfirmedSearchTerm(searchTerm);
                setShowSuggestions(false);
              }}
            >
              Tìm kiếm
            </button>
          </div>

          {showSuggestions && suggestions.length > 0 && (
            <ul ref={suggestionBoxRef} className="suggestions-dropdown">
              {isGroupedSuggestions
                ? suggestions.map((group, groupIndex) => (
                    <React.Fragment key={groupIndex}>
                      <li className="suggestion-group-header">{group.label}</li>
                      {group.items.map((item, index) => (
                        <li
                          key={`${groupIndex}-${index}`}
                          className="suggestion-item"
                          onClick={() => {
                            const keyword =
                              typeof item === "string" ? item : item.term;
                            setSearchTerm(keyword);
                            setShowSuggestions(false);
                          }}
                        >
                          <span className="suggestion-text">
                            {typeof item === "string"
                              ? item
                              : item.term || "Không có từ khóa"}
                          </span>
                        </li>
                      ))}
                    </React.Fragment>
                  ))
                : suggestions.map((item, index) => (
                    <li
                      key={index}
                      className="suggestion-item"
                      onClick={() => {
                        setSearchTerm(item);
                        setShowSuggestions(false);
                      }}
                    >
                      <span className="suggestion-text">{item}</span>
                    </li>
                  ))}
            </ul>
          )}
        </div>
        <div className="search-content">
          <AllProduct searchTerm={confirmedSearchTerm} />
        </div>
      </div>
    </>
  );
}

export default Search;
